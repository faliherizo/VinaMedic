package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/** Ligne de {@code microbiologie.version_antibiogramme} : insérée une fois, jamais modifiée ni supprimée (ADR 0043). */
@Entity
@Immutable
@Table(schema = "microbiologie", name = "version_antibiogramme")
@IdClass(VersionAntibiogrammeJpa.Cle.class)
public class VersionAntibiogrammeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "antibiogramme_id")
    private UUID antibiogrammeId;

    @Id
    @Column(name = "numero")
    private int numero;

    @Column(nullable = false)
    private String statut;

    @Column(name = "organisme_id", nullable = false)
    private UUID organismeId;

    @Column(name = "type_specimen_id", nullable = false)
    private UUID typeSpecimenId;

    @Column(name = "sejour_id")
    private UUID sejourId;

    @Column(name = "preleve_le", nullable = false)
    private LocalDateTime preleveLe;

    @Column(name = "recu_le", nullable = false)
    private Instant recuLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID antibiogrammeId, int numero) implements Serializable {
    }

    protected VersionAntibiogrammeJpa() {
    }

    public VersionAntibiogrammeJpa(UUID locataireId, UUID antibiogrammeId, VersionAntibiogramme version) {
        this.locataireId = locataireId;
        this.antibiogrammeId = antibiogrammeId;
        this.numero = version.numero();
        this.statut = version.statut().name();
        this.organismeId = version.constats().organisme();
        this.typeSpecimenId = version.constats().typeSpecimen();
        this.sejourId = version.constats().sejour().orElse(null);
        this.preleveLe = version.constats().preleveLe();
        this.recuLe = version.recuLe();
    }

    public int numero() {
        return numero;
    }

    public String statut() {
        return statut;
    }

    public UUID organismeId() {
        return organismeId;
    }

    public UUID typeSpecimenId() {
        return typeSpecimenId;
    }

    public UUID sejourId() {
        return sejourId;
    }

    public LocalDateTime preleveLe() {
        return preleveLe;
    }

    public Instant recuLe() {
        return recuLe;
    }
}
