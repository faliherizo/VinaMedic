package ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.RecevoirAntibiogrammesCommande;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.TraductionAntibiogrammeMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.evenement.AntibiogrammeRecu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.ResultatIntrouvable;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.service.ClassementObservations;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.AntibiogrammeId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatClasse;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ObservationSource;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Réception des antibiogrammes d'un groupe OBR (VM-05) : classement des OBX, traduction, puis, par isolat, création de
 * l'antibiogramme ou ajout d'une version (rien si le contenu est inchangé), et publication de {@link AntibiogrammeRecu}, dans
 * l'unité de travail du message (ADR 0012). Pour un tenant dont le module est désactivé (ADR 0019), les OBX sont ignorées : ses
 * cultures restent reçues par le laboratoire comme avant VM-05 (ADR 0043).
 */
public class RecevoirAntibiogrammesGestionnaire {

    static final String MODULE = "microbiologie";

    private final AntibiogrammeRepository antibiogrammes;
    private final TraductionAntibiogrammeMappeur traduction;
    private final Laboratoire laboratoire;
    private final Services services;

    /** Ports publiés du laboratoire : codes d'observation d'organisme et résultat déjà reçu. */
    public record Laboratoire(CataloguesLaboratoire catalogues, HistoriqueResultats resultats) {
    }

    /** Services techniques injectés : identifiants, horloge, publication des événements, modules désactivés du tenant. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge, PublicateurEvenements publicateur,
                           ModulesInactifs modules) {
    }

    /** Ce que la réception d'un groupe partage entre ses isolats. */
    private record Contexte(LocataireId locataire, AntibiogrammesRecusVue recus, ResultatHistoriqueVue resultat,
                            StatutAntibiogramme statut, Instant recuLe) {
    }

    public RecevoirAntibiogrammesGestionnaire(AntibiogrammeRepository antibiogrammes,
                                              TraductionAntibiogrammeMappeur traduction, Laboratoire laboratoire,
                                              Services services) {
        this.antibiogrammes = antibiogrammes;
        this.traduction = traduction;
        this.laboratoire = laboratoire;
        this.services = services;
    }

    public void traiter(RecevoirAntibiogrammesCommande commande) {
        LocataireId locataire = commande.locataire();
        AntibiogrammesRecusVue recus = commande.recus();
        if (services.modules().modulesInactifs(locataire).contains(MODULE)) {
            return;
        }
        List<IsolatClasse> isolats = ClassementObservations.classer(observations(recus),
                laboratoire.catalogues().codesObservationOrganisme(locataire));
        if (isolats.isEmpty()) {
            return;
        }
        TraductionAntibiogrammeMappeur.Traducteur traducteur = traduction.preparer(locataire, recus.systemeSource());
        ResultatHistoriqueVue resultat = laboratoire.resultats().parOrigine(locataire, recus.systemeSource(),
                recus.identifiantSource()).orElseThrow(ResultatIntrouvable::new);
        Contexte contexte = new Contexte(locataire, recus, resultat, StatutAntibiogramme.lire(recus.statut()),
                services.horloge().maintenant());
        isolats.forEach(isolat -> recevoir(contexte, isolat, new VersionAntibiogramme.Constats(
                traducteur.organisme(isolat.codeOrganisme()), resultat.typeSpecimen(), resultat.sejour(), resultat.preleveLe(),
                isolat.sensibilites().stream().map(traducteur::sensibilite).toList())));
    }

    private void recevoir(Contexte contexte, IsolatClasse isolat, VersionAntibiogramme.Constats constats) {
        ResultatRef resultat = new ResultatRef(contexte.resultat().resultat());
        Optional<Antibiogramme> existant = antibiogrammes.parIsolat(contexte.locataire(), resultat, isolat.numero());
        VersionAntibiogramme.Reception reception = new VersionAntibiogramme.Reception(contexte.statut(), constats,
                contexte.recuLe());
        if (existant.isEmpty()) {
            Antibiogramme nouveau = Antibiogramme.recevoir(new AntibiogrammeId(services.generateur().nouveau()),
                    contexte.locataire(), rattachement(contexte, resultat, isolat), reception);
            antibiogrammes.ajouter(nouveau);
            publier(nouveau);
            return;
        }
        if (existant.get().reviser(reception)) {
            antibiogrammes.ajouterVersion(existant.get());
            publier(existant.get());
        }
    }

    private static Antibiogramme.Rattachement rattachement(Contexte contexte, ResultatRef resultat, IsolatClasse isolat) {
        return new Antibiogramme.Rattachement(new PatientRef(contexte.resultat().patient()), resultat,
                new OrigineAntibiogramme(contexte.recus().systemeSource(), contexte.recus().identifiantSource()), isolat.numero(),
                InstallationRef.lire(contexte.recus().installationId()).valeur());
    }

    private void publier(Antibiogramme antibiogramme) {
        VersionAntibiogramme version = antibiogramme.courante();
        services.publicateur().publier(new AntibiogrammeRecu(antibiogramme.locataire(), antibiogramme.id().valeur(),
                antibiogramme.rattachement().resultat().valeur(), antibiogramme.rattachement().patient().valeur(),
                version.constats().sejour(), version.constats().organisme(), version.statut().name(), version.numero(),
                version.constats().preleveLe(), version.constats().sensibilites().stream()
                .map(ligne -> new AntibiogrammeRecu.Sensibilite(ligne.antimicrobien().valeur(), ligne.interpretation().name()))
                .toList()));
    }

    private static List<ObservationSource> observations(AntibiogrammesRecusVue recus) {
        return recus.observations().stream().map(observation -> new ObservationSource(observation.code(),
                observation.sousIdentifiant(), observation.valeur(), observation.unite(), observation.interpretation(),
                observation.methode())).toList();
    }
}
