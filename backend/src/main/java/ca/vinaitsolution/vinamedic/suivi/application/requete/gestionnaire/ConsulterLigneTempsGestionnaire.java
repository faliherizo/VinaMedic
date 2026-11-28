package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ConsulterLigneTempsRequete;
import ca.vinaitsolution.vinamedic.suivi.application.vue.LigneTempsVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.LigneTempsConsultee;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FenetreJours;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Ligne du temps d'un usager (VM-08, séquence S2) composée à la lecture des ports publiés (ADR 0049). Ordre voulu : fenêtre
 * validée, usager vérifié dans le tenant (sinon 404, rien de consigné), consultation consignée de façon synchrone (EF-34 ; un échec
 * interrompt tout), puis seulement les lectures cliniques.
 */
public class ConsulterLigneTempsGestionnaire {

    private final RepertoirePatients patients;
    private final SejoursPatient sejours;
    private final Sources sources;
    private final Services services;

    /**
     * Familles composées : antibiotiques (pharmacie), cultures et analyses (laboratoire, microbiologie). Classe plutôt que record :
     * aucun accesseur public, la seule lecture exposée du gestionnaire reste {@link #traiter}.
     */
    public static final class Sources {

        private final AntibiotiquesLigneTempsGestionnaire antibiotiques;
        private final ResultatsLigneTempsGestionnaire resultats;

        public Sources(AntibiotiquesLigneTempsGestionnaire antibiotiques, ResultatsLigneTempsGestionnaire resultats) {
            this.antibiotiques = antibiotiques;
            this.resultats = resultats;
        }
    }

    /** Services techniques injectés : horloge (fenêtre par défaut), publication synchrone de la consultation. */
    public static final class Services {

        private final Horloge horloge;
        private final PublicateurEvenements publicateur;

        public Services(Horloge horloge, PublicateurEvenements publicateur) {
            this.horloge = horloge;
            this.publicateur = publicateur;
        }
    }

    public ConsulterLigneTempsGestionnaire(RepertoirePatients patients, SejoursPatient sejours, Sources sources,
                                           Services services) {
        this.patients = patients;
        this.sejours = sejours;
        this.sources = sources;
        this.services = services;
    }

    /**
     * Ligne du temps bornée par construction : fenêtre d'au plus 92 jours, chaque famille lue sous une limite explicite dont le
     * dépassement est refusé (jamais tronqué).
     */
    @ReferentielBorne
    public LigneTempsVue traiter(ConsulterLigneTempsRequete requete) {
        FenetreJours fenetre = FenetreJours.demandee(requete.du(), requete.au(), services.horloge.aujourdhui());
        LocataireId locataire = requete.locataire();
        UUID patient = requete.patient();
        if (!patients.existe(locataire, patient.toString())) {
            throw new PatientInconnu();
        }
        services.publicateur.publier(new LigneTempsConsultee(locataire, requete.acteur(), patient, fenetre.du(), fenetre.au()));
        return new LigneTempsVue(patient, fenetre.du(), fenetre.au(), sejours(locataire, patient, fenetre),
                sources.antibiotiques.antibiotiques(locataire, patient, fenetre),
                sources.resultats.cultures(locataire, patient, fenetre), sources.resultats.analyses(locataire, patient, fenetre));
    }

    private List<LigneTempsVue.SejourVue> sejours(LocataireId locataire, UUID patient, FenetreJours fenetre) {
        return sejours.chevauchant(locataire, patient.toString(), fenetre.du(), fenetre.au()).stream()
                .map(sejour -> new LigneTempsVue.SejourVue(sejour.id(), sejour.admisLe(), sejour.admisLe().toLocalDate(),
                        sejour.sortiLe(), sejour.sortiLe().map(LocalDateTime::toLocalDate))).toList();
    }
}
