package ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Ligne de {@code consommation.conversion_unite} : insérée une fois, jamais modifiée ni supprimée (ajout seul, ADR 0047). */
@Entity
@Immutable
@Table(schema = "consommation", name = "conversion_unite")
@IdClass(ConversionUniteJpa.Cle.class)
public class ConversionUniteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "unite_source", nullable = false)
    private String uniteSource;

    @Column(name = "unite_cible", nullable = false)
    private String uniteCible;

    @Column(nullable = false, precision = 24, scale = 12)
    private BigDecimal facteur;

    @Column(name = "definie_le", nullable = false)
    private Instant definieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected ConversionUniteJpa() {
    }

    public ConversionUniteJpa(ConversionUnite conversion) {
        this.locataireId = conversion.locataire().valeur();
        this.id = conversion.id().valeur();
        this.uniteSource = conversion.definition().source().valeur();
        this.uniteCible = conversion.definition().cible().valeur();
        this.facteur = conversion.definition().facteur().valeur();
        this.definieLe = conversion.definieLe();
    }

    public UUID id() {
        return id;
    }

    public String uniteSource() {
        return uniteSource;
    }

    public String uniteCible() {
        return uniteCible;
    }

    public BigDecimal facteur() {
        return facteur;
    }
}
