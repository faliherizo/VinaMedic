package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Patient transmis (PID) : nom, naissance (PID-7), identifiants (PID-3), sexe (PID-8, code source) ; jamais affichés. */
public record PatientTransmis(String nom, String prenom, Optional<LocalDate> naissance, List<Identifiant> identifiants,
                              Optional<String> sexe) {

    /** Identifiant transmis (PID-3) : valeur et code HL7 du type (MR, JHN…). */
    public record Identifiant(String valeur, String codeHl7) {

        @Override
        public String toString() {
            return "Identifiant[codeHl7=" + codeHl7 + ", valeur=***]";
        }
    }

    public PatientTransmis {
        identifiants = List.copyOf(identifiants);
        Objects.requireNonNull(sexe, "sexe");
    }

    @Override
    public String toString() {
        return "PatientTransmis[identifiants=" + identifiants + "]";
    }
}
