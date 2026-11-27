package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Ligne de {@code pharmacie.periode_surveillance} ; {@code fin} nulle : période en cours. */
@Embeddable
public class PeriodeSurveillanceJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(nullable = false)
    private LocalDate debut;

    @Column
    private LocalDate fin;

    protected PeriodeSurveillanceJpa() {
    }

    public PeriodeSurveillanceJpa(UUID locataireId, PeriodeSurveillance periode) {
        this.locataireId = locataireId;
        this.debut = periode.debut();
        this.fin = periode.fin().orElse(null);
    }

    public LocalDate debut() {
        return debut;
    }

    public Optional<LocalDate> fin() {
        return Optional.ofNullable(fin);
    }
}
