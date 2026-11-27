package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Ligne de {@code pharmacie.ddd_reference} : une DDD par voie et date d'effet. */
@Embeddable
public class DddReferenceJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(nullable = false)
    private String voie;

    @Column(name = "effet_du", nullable = false)
    private LocalDate effetDu;

    @Column(nullable = false, precision = 11, scale = 4)
    private BigDecimal quantite;

    @Column(nullable = false)
    private String unite;

    protected DddReferenceJpa() {
    }

    public DddReferenceJpa(UUID locataireId, DddReference reference) {
        this.locataireId = locataireId;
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
