package ca.vinaitsolution.vinamedic.pharmacie.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AdministrationRefusee;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DoseAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescription;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.SejourRef;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne de l'historique des administrations reçues d'un système source (VM-04, ADR 0042) : un fait, jamais modifié ni effacé. Une
 * correction reçue plus tard (remplacement, annulation) est une nouvelle ligne qui <em>clôt</em> celle qu'elle corrige ; une
 * administration est « en vigueur » tant qu'aucune ligne ne la clôt. Invariant : seul un ajout ne clôt rien.
 */
public record Administration(AdministrationId id, LocataireId locataire, OrigineAdministration origine,
                             ActionAdministration action, Optional<AdministrationId> cloture, Faits faits, Instant recueLe) {

    /** Ce que la source a transmis de la dose, déjà traduit dans le référentiel du tenant. */
    public record Faits(PatientRef patient, Optional<SejourRef> sejour, DoseAdministree dose, LocalDateTime administreeLe,
                        Prescription prescription) {

        public Faits {
            Objects.requireNonNull(patient, "patient");
            Objects.requireNonNull(sejour, "sejour");
            Objects.requireNonNull(dose, "dose");
            Objects.requireNonNull(administreeLe, "administreeLe");
            Objects.requireNonNull(prescription, "prescription");
        }
    }

    public Administration {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(cloture, "cloture");
        Objects.requireNonNull(faits, "faits");
        Objects.requireNonNull(recueLe, "recueLe");
        if ((action == ActionAdministration.AJOUT) != cloture.isEmpty()) {
            throw new IllegalArgumentException("seul un ajout ne clôt aucune administration");
        }
    }

    /** Administration reçue pour la première fois, sous cette identité dans le tenant. */
    public static Administration recue(Identite identite, OrigineAdministration origine, Faits faits, Instant recueLe) {
        return new Administration(identite.id(), identite.locataire(), origine, ActionAdministration.AJOUT, Optional.empty(),
                faits, recueLe);
    }

    /** Identifiant de la ligne et son tenant. */
    public record Identite(AdministrationId id, LocataireId locataire) {
    }

    /** Nouvelle ligne qui remplace celle-ci par les valeurs corrigées, portée par le message {@code controle}. */
    public Administration remplaceePar(AdministrationId nouvelle, String controle, Faits corriges, Instant recueLe) {
        exigerEnVigueurPossible();
        return new Administration(nouvelle, locataire, origine.parLeMessage(controle), ActionAdministration.REMPLACEMENT,
                Optional.of(id), corriges, recueLe);
    }

    /** Nouvelle ligne qui annule celle-ci ; elle en recopie les valeurs pour rester lisible seule. */
    public Administration annuleePar(AdministrationId nouvelle, String controle, Instant recueLe) {
        exigerEnVigueurPossible();
        return new Administration(nouvelle, locataire, origine.parLeMessage(controle), ActionAdministration.ANNULATION,
                Optional.of(id), faits, recueLe);
    }

    /** Jour de l'administration, à l'heure locale transmise par l'établissement (au jour près, EF-25). */
    public LocalDate jour() {
        return faits.administreeLe().toLocalDate();
    }

    /** Fait publié aux autres modules, en types neutres. */
    public AdministrationEnregistree evenement() {
        return new AdministrationEnregistree(locataire, id.valeur(), faits.patient().valeur(),
                faits.sejour().map(SejourRef::valeur), faits.dose().code().valeur(), faits.dose().voie().code(), jour(),
                action.name());
    }

    /** Une annulation n'est jamais en vigueur : elle ne se corrige pas. */
    private void exigerEnVigueurPossible() {
        if (action == ActionAdministration.ANNULATION) {
            throw AdministrationRefusee.originaleInconnue();
        }
    }
}
