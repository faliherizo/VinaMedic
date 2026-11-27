package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne de {@code pharmacie.periode_surveillance} : insérée une fois ; seule sa fin se pose, par une mise à jour ciblée de la
 * période en cours (ADR 0041), jamais par Hibernate (entité immuable).
 */
@Entity
@Immutable
@Table(schema = "pharmacie", name = "periode_surveillance")
@IdClass(PeriodeSurveillanceJpa.Cle.class)
public class PeriodeSurveillanceJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "antimicrobien_id")
    private UUID antimicrobienId;

    @Id
    @Column(name = "debut")
    private LocalDate debut;

    @Column
    private LocalDate fin;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID antimicrobienId, LocalDate debut) implements Serializable {
    }

    protected PeriodeSurveillanceJpa() {
    }

    public PeriodeSurveillanceJpa(UUID locataireId, UUID antimicrobienId, PeriodeSurveillance periode) {
        this.locataireId = locataireId;
        this.antimicrobienId = antimicrobienId;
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
