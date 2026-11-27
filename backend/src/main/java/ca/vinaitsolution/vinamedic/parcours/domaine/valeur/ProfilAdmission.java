package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Objects;
import java.util.Optional;

/**
 * Profil démographique du patient à l'admission (ST-20, ADR 0032) : code de sexe reçu du système d'admission et âge en années
 * révolues à la date d'admission. La date de naissance n'est jamais conservée (principe de nécessité).
 */
public record ProfilAdmission(Optional<CodeSource> sexe, Optional<Integer> age) {

    /** Âge au-delà duquel une naissance transmise est tenue pour erronée. */
    public static final int AGE_MAXIMAL = 150;
    public static final ProfilAdmission INCONNU = new ProfilAdmission(Optional.empty(), Optional.empty());

    public ProfilAdmission {
        Objects.requireNonNull(sexe, "sexe");
        Objects.requireNonNull(age, "age");
        if (age.filter(annees -> annees < 0 || annees > AGE_MAXIMAL).isPresent()) {
            throw new IllegalArgumentException("âge hors bornes");
        }
    }

    /** Profil d'une admission : âge révolu au jour de l'admission ; une naissance postérieure ou trop ancienne donne un âge inconnu. */
    public static ProfilAdmission aLAdmission(Optional<CodeSource> sexe, Optional<LocalDate> naissance, LocalDateTime admission) {
        Optional<Integer> age = naissance.filter(date -> !date.isAfter(admission.toLocalDate()))
                .map(date -> Period.between(date, admission.toLocalDate()).getYears())
                .filter(annees -> annees <= AGE_MAXIMAL);
        return new ProfilAdmission(sexe, age);
    }
}
