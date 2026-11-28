package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.time.LocalDate;
import java.util.Objects;

/** Période lue par le port publié {@code AdministrationsPatient} : jours inclus, du premier au dernier (types neutres). */
public record PeriodeAdministrationsVue(LocalDate du, LocalDate au) {

    public PeriodeAdministrationsVue {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
