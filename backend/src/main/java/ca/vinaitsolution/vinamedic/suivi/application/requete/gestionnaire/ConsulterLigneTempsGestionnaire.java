package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ConsulterLigneTempsRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers;
import ca.vinaitsolution.vinamedic.suivi.application.service.SourcesLigneTemps;
import ca.vinaitsolution.vinamedic.suivi.application.vue.LigneTempsVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.LigneTempsConsultee;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FenetreJours;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Ligne du temps d'un usager (VM-08, séquence S2) composée à la lecture des ports publiés (ADR 0049). Ordre voulu : fenêtre
 * validée, usager vérifié dans le tenant et dans la portée d'installation de l'utilisateur (sinon 404, rien de consigné), consultation consignée de façon synchrone (EF-34 ; un échec
 * interrompt tout), puis seulement les lectures cliniques. Une famille dont le module est désactivé pour le tenant n'est pas lue.
 */
public class ConsulterLigneTempsGestionnaire {

    static final String PARCOURS = "parcours";
    static final String PHARMACIE = "pharmacie";
    static final String LABORATOIRE = "laboratoire";
    static final String MICROBIOLOGIE = "microbiologie";

    private final PorteeUsagers usagers;
    private final SourcesLigneTemps sources;
    private final Horloge horloge;
    private final PublicateurEvenements publicateur;

    public ConsulterLigneTempsGestionnaire(PorteeUsagers usagers, SourcesLigneTemps sources, Horloge horloge,
                                           PublicateurEvenements publicateur) {
        this.usagers = usagers;
        this.sources = sources;
        this.horloge = horloge;
        this.publicateur = publicateur;
    }

    @LectureComposeeBornee(borne = "fenêtre ≤ 92 jours ; ≤ 3 000 lignes jour × molécule × voie × unité, ≤ 500 cultures, ≤ 1 000 "
            + "antibiogrammes, ≤ 5 000 mesures, ≤ 200 séjours ; dépassement refusé (422), jamais tronqué")
    public LigneTempsVue traiter(ConsulterLigneTempsRequete requete) {
        FenetreJours fenetre = FenetreJours.demandee(requete.du(), requete.au(), horloge.aujourdhui());
        LocataireId locataire = requete.locataire();
        UUID patient = requete.patient();
        if (!usagers.estVisible(locataire, new UsagerRef(patient), PorteeListes.LIRE_LIGNE_TEMPS)) {
            throw new PatientInconnu();
        }
        publicateur.publier(new LigneTempsConsultee(locataire, requete.acteur(), patient, fenetre.du(), fenetre.au()));
        Set<String> inactifs = sources.modules().modulesInactifs(locataire);
        boolean avecLaboratoire = !inactifs.contains(LABORATOIRE);
        return new LigneTempsVue(patient, fenetre.du(), fenetre.au(),
                inactifs.contains(PARCOURS) ? List.of() : sejours(locataire, patient, fenetre),
                inactifs.contains(PHARMACIE) ? List.of() : sources.antibiotiques().antibiotiques(locataire, patient, fenetre),
                avecLaboratoire ? sources.resultats().cultures(locataire, patient, fenetre, !inactifs.contains(MICROBIOLOGIE))
                        : List.of(),
                avecLaboratoire ? sources.resultats().analyses(locataire, patient, fenetre) : List.of());
    }

    private List<LigneTempsVue.SejourVue> sejours(LocataireId locataire, UUID patient, FenetreJours fenetre) {
        return sources.sejours().chevauchant(locataire, patient.toString(), fenetre.du(), fenetre.au()).stream()
                .map(sejour -> new LigneTempsVue.SejourVue(sejour.id(), sejour.admisLe(), sejour.admisLe().toLocalDate(),
                        sejour.sortiLe(), sejour.sortiLe().map(LocalDateTime::toLocalDate))).toList();
    }
}
