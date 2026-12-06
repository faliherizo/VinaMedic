package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.ResumeAlertesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import ca.vinaitsolution.vinamedic.suivi.application.critere.CriteresListeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.mappeur.ListesTravailMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTropVolumineuse;
import ca.vinaitsolution.vinamedic.suivi.domaine.service.CompositionListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FuseauPlateforme;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Compose les usagers d'une liste (EF-09, EF-17, ADR 0053) : séjours en cours de la portée (au plus {@value #BORNE}, sinon refus),
 * entrées de la liste, dernier séjour des usagers ajoutés, résumé des alertes ouvertes ; membres hors de la portée d'installation
 * de l'utilisateur écartés ; filtres « en alerte », médecin, motif et spécialité (VM-26) puis tri. Aucune page : la page et l'export en découlent.
 */
public class CompositionUsagersListe {

    /** Membres lus dans la portée d'une liste ; au-delà, la liste est refusée (jamais tronquée). */
    public static final int BORNE = 500;
    static final String PARCOURS = "parcours";
    static final String DECISION = "decision";

    private final SourcesListe sources;
    private final PorteeListes portee;
    private final Horloge horloge;
    private final FuseauPlateforme fuseau;

    public CompositionUsagersListe(SourcesListe sources, PorteeListes portee, Horloge horloge, FuseauPlateforme fuseau) {
        this.sources = sources;
        this.portee = portee;
        this.horloge = horloge;
        this.fuseau = fuseau;
    }

    public List<UsagerListeVue> composer(LocataireId locataire, ListeTravail liste, CriteresListeTravail criteres) {
        Set<String> inactifs = sources.modules().modulesInactifs(locataire);
        boolean avecParcours = !inactifs.contains(PARCOURS);
        List<SejourEnCoursVue> dansLaPortee = avecParcours ? dansLaPortee(locataire, liste) : List.of();
        List<EntreeListe> entrees = sources.entrees().deLaListe(locataire, liste.id());
        List<CompositionListe.Membre> membres = CompositionListe.composer(
                dansLaPortee.stream().map(sejour -> new UsagerRef(sejour.patientId())).toList(), entrees);
        Map<UUID, SejourEnCoursVue> sejours = new HashMap<>();
        dansLaPortee.forEach(sejour -> sejours.putIfAbsent(sejour.patientId(), sejour));
        if (avecParcours) {
            ajoutesHorsPortee(locataire, membres, sejours);
        }
        List<CompositionListe.Membre> visibles = visibles(membres, sejours);
        Map<UUID, ResumeAlertesVue> alertes = inactifs.contains(DECISION) ? Map.of() : alertes(locataire, visibles);
        LocalDateTime maintenant = LocalDateTime.ofInstant(horloge.maintenant(), fuseau.zone());
        return visibles.stream().map(membre -> usager(membre, Optional.ofNullable(sejours.get(membre.usager().valeur())),
                        Optional.ofNullable(alertes.get(membre.usager().valeur())), maintenant))
                .filter(usager -> !criteres.enAlerteSeulement() || usager.alertes().ouvertes() > 0)
                .filter(usager -> retient(criteres, usager))
                .sorted(TriUsagersListe.comparateur(criteres.tri(), criteres.estDescendant())).toList();
    }

    private static boolean retient(CriteresListeTravail criteres, UsagerListeVue usager) {
        Optional<UsagerListeVue.Clinique> clinique = usager.sejour().map(UsagerListeVue.SejourVue::clinique);
        return criteres.filtres().retient(clinique.flatMap(UsagerListeVue.Clinique::medecin).map(UsagerListeVue.MedecinVue::code),
                clinique.flatMap(UsagerListeVue.Clinique::motif).map(UsagerListeVue.CodeVue::code),
                clinique.flatMap(UsagerListeVue.Clinique::specialite).map(UsagerListeVue.CodeVue::code));
    }

    /**
     * Membres dont le séjour est dans la portée d'installation de l'utilisateur (CLAUDE.md règle 8) ; un membre sans séjour n'est
     * visible que d'un utilisateur dont la permission vaut pour tout le tenant.
     */
    private List<CompositionListe.Membre> visibles(List<CompositionListe.Membre> membres, Map<UUID, SejourEnCoursVue> sejours) {
        boolean sansRestriction = !portee.estRestreinte();
        return membres.stream().filter(membre -> Optional.ofNullable(sejours.get(membre.usager().valeur()))
                .map(sejour -> portee.autorise(sejour.installationId())).orElse(sansRestriction)).toList();
    }

    private Map<UUID, ResumeAlertesVue> alertes(LocataireId locataire, List<CompositionListe.Membre> membres) {
        return sources.alertes().ouvertes(locataire, membres.stream().map(membre -> membre.usager().valeur().toString())
                .collect(Collectors.toSet()), horloge.aujourdhui());
    }

    private List<SejourEnCoursVue> dansLaPortee(LocataireId locataire, ListeTravail liste) {
        Optional<LotSejoursEnCoursVue> lot = liste.portee().unite()
                .map(unite -> sources.sejours().dansLUnite(locataire, unite.toString(), BORNE))
                .or(() -> liste.portee().specialite().map(code -> sources.sejours().deLaSpecialite(locataire, code, BORNE)));
        if (lot.filter(LotSejoursEnCoursVue::depasse).isPresent()) {
            throw new ListeTropVolumineuse();
        }
        return lot.map(LotSejoursEnCoursVue::sejours).orElse(List.of());
    }

    private void ajoutesHorsPortee(LocataireId locataire, List<CompositionListe.Membre> membres, Map<UUID, SejourEnCoursVue> sejours) {
        Set<String> sansSejour = membres.stream().map(membre -> membre.usager().valeur()).filter(usager -> !sejours.containsKey(usager))
                .map(UUID::toString).collect(Collectors.toSet());
        if (!sansSejour.isEmpty()) {
            sources.sejours().derniersDe(locataire, sansSejour).forEach(sejour -> sejours.putIfAbsent(sejour.patientId(), sejour));
        }
    }

    private static UsagerListeVue usager(CompositionListe.Membre membre, Optional<SejourEnCoursVue> sejour,
                                         Optional<ResumeAlertesVue> alertes, LocalDateTime maintenant) {
        return new UsagerListeVue(membre.usager().valeur(), membre.origine().name(),
                membre.entree().map(ListesTravailMappeur::entreeDuMembre), sejour.map(vue -> sejour(vue, maintenant)),
                alertes.map(resume -> new UsagerListeVue.AlertesVue(resume.ouvertes(), resume.nouvellesDuJour(),
                        Optional.of(resume.prioriteCode()), Optional.of(resume.prioriteRang()))).orElse(UsagerListeVue.AlertesVue.AUCUNE),
                Optional.empty());
    }

    private static UsagerListeVue.SejourVue sejour(SejourEnCoursVue sejour, LocalDateTime maintenant) {
        SejourEnCoursVue.Periode periode = sejour.periode();
        long duree = Math.max(0, Duration.between(periode.admisLe(), periode.sortiLe().orElse(maintenant)).toDays());
        SejourEnCoursVue.Clinique clinique = sejour.clinique();
        return new UsagerListeVue.SejourVue(sejour.id(), sejour.installationId(),
                new UsagerListeVue.Lieu(sejour.localisation().uniteId(), sejour.localisation().depuis()),
                new UsagerListeVue.Periode(periode.admisLe(), periode.sortiLe(), duree),
                new UsagerListeVue.Clinique(clinique.specialite().map(CompositionUsagersListe::code),
                        clinique.medecin().map(medecin -> new UsagerListeVue.MedecinVue(medecin.code(), medecin.nom())),
                        clinique.motif().map(CompositionUsagersListe::code), clinique.profil().sexe(), clinique.profil().age()));
    }

    private static UsagerListeVue.CodeVue code(CliniqueVue.CodeVue code) {
        return new UsagerListeVue.CodeVue(code.code(), code.libelles());
    }
}
