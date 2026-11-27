package ca.vinaitsolution.vinamedic.patient.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Intention de créer un patient avec ses identifiants saisis (valeurs brutes, validées par le référentiel du tenant). */
public record CreerPatientCommande(LocataireId locataire, String nom, String prenom, LocalDate dateNaissance,
                                   List<Identifiant> identifiants, Optional<Sexe> sexe) {

    public CreerPatientCommande {
        identifiants = List.copyOf(identifiants);
        Objects.requireNonNull(sexe, "sexe");
    }

    /** Sexe d'un patient (ST-13 bis) : valeur choisie dans le catalogue désigné, ou code transmis par un système source à traduire. */
    public sealed interface Sexe permits Choisi, Transmis {
    }

    /** Valeur du catalogue des sexes choisie à la saisie. */
    public record Choisi(UUID valeur) implements Sexe {
    }

    /** Code PID-8 transmis par ce système source, traduit par les correspondances du tenant (MT-04, règle 7). */
    public record Transmis(String systemeSource, String code) implements Sexe {
    }

    /** Identifiant saisi : code du type, installation émettrice éventuelle, valeur. */
    public record Identifiant(String codeType, Optional<UUID> installation, String valeur) {

        @Override
        public String toString() {
            return "Identifiant[codeType=" + codeType + ", valeur=***]";
        }
    }
}
