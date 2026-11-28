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
import java.util.Set;

/**
 * Réception des antibiogrammes d'un groupe OBR (VM-05) : classement des OBX, traduction, puis, par isolat, création de
 * l'antibiogramme ou ajout d'une version (rien si le contenu est inchangé), et publication de {@link AntibiogrammeRecu}, dans
 * l'unité de travail du message (ADR 0012). Un groupe définitif retire les isolats du résultat qu'il ne déclare plus. Un OBR enfant
 * enrichit l'isolat de son parent, avec son propre statut. Pour un tenant dont le module est désactivé (ADR 0019), les OBX sont
 * ignorées : ses cultures restent reçues par le laboratoire comme avant VM-05 (ADR 0043).
 */
public class RecevoirAntibiogrammesGestionnaire {

    static final String MODULE = "microbiologie";

    private final AntibiogrammeRepository antibiogrammes;
    private final TraductionAntibiogrammeGestionnaire traduction;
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
    private record Contexte(LocataireId locataire, OrigineAntibiogramme origine, String installation, String statut,
                            Instant recuLe) {
    }

    public RecevoirAntibiogrammesGestionnaire(AntibiogrammeRepository antibiogrammes,
                                              TraductionAntibiogrammeGestionnaire traduction, Laboratoire laboratoire,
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
        List<String> codes = laboratoire.catalogues().codesObservationOrganisme(locataire);
        List<ObservationSource> observations = observations(recus);
        String identifiant = recus.parent().map(AntibiogrammesRecusVue.Parent::identifiantSource).orElse(recus.identifiantSource());
        Contexte contexte = new Contexte(locataire, new OrigineAntibiogramme(recus.systemeSource(), identifiant),
                recus.installationId(), recus.statut(), services.horloge().maintenant());
        if (recus.parent().isPresent()) {
            AntibiogrammesRecusVue.Parent parent = recus.parent().get();
            recevoir(contexte, ClassementObservations.classerEnfant(observations, codes, parent.isolat(), parent.codeOrganisme()));
            return;
        }
        List<Antibiogramme> existants = antibiogrammes.parOrigine(locataire, contexte.origine());
        recevoir(contexte, ClassementObservations.classer(observations, codes));
        retirer(contexte, existants, ClassementObservations.isolatsDeclares(observations, codes));
    }

    private void recevoir(Contexte contexte, List<IsolatClasse> isolats) {
        if (isolats.isEmpty()) {
            return;
        }
        StatutAntibiogramme statut = StatutAntibiogramme.lire(contexte.statut());
        TraductionAntibiogrammeGestionnaire.Traducteur traducteur = traduction.preparer(contexte.locataire(),
                contexte.origine().systemeSource());
        ResultatHistoriqueVue resultat = laboratoire.resultats().parOrigine(contexte.locataire(),
                contexte.origine().systemeSource(), contexte.origine().identifiant()).orElseThrow(ResultatIntrouvable::new);
        isolats.forEach(isolat -> recevoir(contexte, resultat, isolat, new VersionAntibiogramme.Reception(statut,
                new VersionAntibiogramme.Constats(traducteur.organisme(isolat.codeOrganisme()), resultat.typeSpecimen(),
                        resultat.sejour(), resultat.preleveLe(), isolat.sensibilites().stream().map(traducteur::sensibilite)
                        .toList()), contexte.recuLe())));
    }

    private void recevoir(Contexte contexte, ResultatHistoriqueVue resultat, IsolatClasse isolat,
                          VersionAntibiogramme.Reception reception) {
        Optional<Antibiogramme> existant = antibiogrammes.parIsolat(contexte.locataire(), new ResultatRef(resultat.resultat()),
                isolat.numero());
        if (existant.isEmpty()) {
            Antibiogramme nouveau = Antibiogramme.recevoir(new AntibiogrammeId(services.generateur().nouveau()),
                    contexte.locataire(), new Antibiogramme.Rattachement(new PatientRef(resultat.patient()),
                            new ResultatRef(resultat.resultat()), contexte.origine(), isolat.numero(),
                            InstallationRef.lire(contexte.installation()).valeur()), reception);
            antibiogrammes.ajouter(nouveau);
            publier(nouveau);
            return;
        }
        if (existant.get().reviser(reception)) {
            antibiogrammes.ajouterVersion(existant.get());
            publier(existant.get());
        }
    }

    /** Un groupe définitif fait foi des isolats de la culture : ceux qu'il ne déclare plus reçoivent une version de retrait. */
    private void retirer(Contexte contexte, List<Antibiogramme> existants, Set<String> declares) {
        if (existants.isEmpty() || !StatutAntibiogramme.lire(contexte.statut()).estDefinitif()) {
            return;
        }
        existants.stream().filter(antibiogramme -> !declares.contains(antibiogramme.rattachement().isolat().valeur()))
                .filter(antibiogramme -> antibiogramme.retirer(contexte.recuLe())).forEach(antibiogramme -> {
                    antibiogrammes.ajouterVersion(antibiogramme);
                    publier(antibiogramme);
                });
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
