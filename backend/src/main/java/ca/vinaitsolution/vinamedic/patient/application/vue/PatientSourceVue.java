package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Patient tel que transmis par un système source (ST-01) : démographie et identifiants (valeurs jamais affichées). */
public record PatientSourceVue(String nom, String prenom, LocalDate dateNaissance, List<Identifiant> identifiants, Optional<Sexe> sexe) {

    public PatientSourceVue {
        identifiants = List.copyOf(identifiants);
        Objects.requireNonNull(sexe, "sexe");
    }

    /** Sexe transmis (PID-8, ST-13 bis) : code du système source, traduit par le module patient. */
    public record Sexe(String systemeSource, String code) {
    }

    /** Identifiant transmis : code du type du tenant, installation émettrice éventuelle (UUID textuel), valeur. */
    public record Identifiant(String codeType, Optional<String> installationId, String valeur) {

        @Override
        public String toString() {
            return "Identifiant[codeType=" + codeType + ", valeur=***]";
        }
    }

    @Override
    public String toString() {
        return "PatientSourceVue[identifiants=" + identifiants + "]";
    }
}
