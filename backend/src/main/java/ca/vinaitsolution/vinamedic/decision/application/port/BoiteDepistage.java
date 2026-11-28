package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.UsagerADepisterVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Boîte d'envoi transactionnelle du dépistage (ADR 0048) : l'usager à dépister est inscrit dans la transaction qui reçoit sa
 * donnée (une réception annulée n'inscrit rien), puis consommé à part, chaque usager dans sa transaction. Une inscription est
 * idempotente par usager : une nouvelle inscription d'un usager déjà inscrit le remet en tête, essais remis à zéro.
 */
public interface BoiteDepistage {

    /** Cause d'une inscription, conservée pour l'exploitation. */
    String EVENEMENT = "EVENEMENT";
    String PASSAGE_QUOTIDIEN = "PASSAGE_QUOTIDIEN";
    String REPORT_ECHU = "REPORT_ECHU";

    /** Réservation d'un lot : jusqu'à {@code lot} usagers dus à {@code maintenant}, réservés pour {@code duree}. */
    record Reservation(Instant maintenant, Duration duree, int lot, int essaisMaximum) {

        public Reservation {
            Objects.requireNonNull(maintenant, "maintenant");
            Objects.requireNonNull(duree, "duree");
        }
    }

    /**
     * Inscrit l'usager dont une donnée du jour {@code jourDonnee} vient d'être reçue, et le suit pour le passage quotidien (le jour
     * le plus récent l'emporte). S'exécute dans la transaction de l'appelant.
     */
    void inscrire(LocataireId locataire, PatientRef patient, LocalDate jourDonnee, Instant le);

    /** Inscrit, en une écriture, les usagers suivis dont la dernière donnée date de {@code depuis} ou plus tard ; rend leur nombre. */
    int inscrireSuivis(LocataireId locataire, LocalDate depuis, Instant le);

    /** Inscrit, en une écriture, les usagers dont une alerte reportée est échue au jour {@code jour} ; rend leur nombre. */
    int inscrireReportsEchus(LocataireId locataire, LocalDate jour, Instant le);

    /** Réserve un lot d'usagers dus, sans attendre ceux qu'une autre instance réserve au même moment. */
    List<UsagerADepisterVue> reserver(LocataireId locataire, Reservation reservation);

    /**
     * Retire l'usager dépisté ; s'il a été réinscrit pendant son dépistage, le libère au contraire pour un nouveau passage.
     * Rend {@code true} s'il est retiré.
     */
    boolean retirer(UsagerADepisterVue usager);

    /**
     * Consigne l'échec du dépistage : essai compté, prochain essai à {@code prochainEssai}, réservation levée ; rend le nombre
     * d'essais en échec (0 si l'usager a été réinscrit entre-temps : il repart à zéro).
     */
    int echouer(UsagerADepisterVue usager, Instant prochainEssai, String erreur);

    /** Nombre d'usagers inscrits du tenant (profondeur de la boîte). */
    long profondeur(LocataireId locataire);
}
