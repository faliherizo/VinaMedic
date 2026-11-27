package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Ligne de {@code pharmacie.ddd_reference} : insérée une fois, jamais modifiée ni supprimée (ADR 0041). */
@Entity
@Immutable
@Table(schema = "pharmacie", name = "ddd_reference")
@IdClass(DddReferenceJpa.Cle.class)
public class DddReferenceJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "antimicrobien_id")
    private UUID antimicrobienId;

    @Id
    @Column(name = "voie")
    private String voie;

    @Id
    @Column(name = "effet_du")
    private LocalDate effetDu;

    @Column(nullable = false, precision = 11, scale = 4)
    private BigDecimal quantite;

    @Column(nullable = false)
    private String unite;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID antimicrobienId, String voie, LocalDate effetDu) implements Serializable {
    }

    protected DddReferenceJpa() {
    }

    public DddReferenceJpa(UUID locataireId, UUID antimicrobienId, DddReference reference) {
        this.locataireId = locataireId;
        this.antimicrobienId = antimicrobienId;
        this.voie = reference.voie().code();
        this.effetDu = reference.effetDu();
        this.quantite = reference.quantite().valeur();
        this.unite = reference.unite().code();
    }

    public String voie() {
        return voie;
    }

    public LocalDate effetDu() {
        return effetDu;
    }

    public BigDecimal quantite() {
        return quantite;
    }

    public String unite() {
        return unite;
    }
}
