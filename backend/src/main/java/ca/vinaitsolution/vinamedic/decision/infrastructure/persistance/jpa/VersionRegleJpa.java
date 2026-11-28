package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Ligne de {@code decision.version_regle} : insérée une fois (ajout seul, ADR 0041) ; sa décision est posée par une écriture
 * conditionnelle de l'adaptateur, jamais par l'entité.
 */
@Entity
@Table(schema = "decision", name = "version_regle")
@IdClass(VersionRegleJpa.Cle.class)
public class VersionRegleJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "regle_id")
    private UUID regleId;

    @Id
    @Column(name = "numero")
    private int numero;

    @Column(nullable = false, updatable = false)
    private String strategie;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String parametres;

    @Column(name = "priorite_code", nullable = false, updatable = false)
    private String prioriteCode;

    @Column(name = "effet_du", nullable = false, updatable = false)
    private LocalDate effetDu;

    @Column(name = "suggestion_fr", nullable = false, updatable = false)
    private String suggestionFr;

    @Column(name = "suggestion_en", updatable = false)
    private String suggestionEn;

    @Column(name = "delai_rearmement_jours", nullable = false, updatable = false)
    private int delaiRearmementJours;

    @Column(name = "est_active", nullable = false, updatable = false)
    private boolean estActive;

    @Column(name = "redige_par", nullable = false, updatable = false)
    private String redigePar;

    @Column(name = "redige_le", nullable = false, updatable = false)
    private Instant redigeLe;

    @Column(nullable = false, updatable = false)
    private String statut;

    @Column(name = "decide_par", updatable = false)
    private String decidePar;

    @Column(name = "decide_le", updatable = false)
    private Instant decideLe;

    @Column(name = "motif_refus", updatable = false)
    private String motifRefus;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID regleId, int numero) implements Serializable {
    }

    /** Contenu d'une ligne de version. */
    public record Ligne(UUID locataireId, UUID regleId, int numero, String strategie, String parametres, String prioriteCode,
                       LocalDate effetDu, String suggestionFr, String suggestionEn, int delaiRearmementJours, boolean estActive,
                       String redigePar, Instant redigeLe, String statut, String decidePar, Instant decideLe, String motifRefus) {
    }

    protected VersionRegleJpa() {
    }

    public VersionRegleJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.regleId = ligne.regleId();
        this.numero = ligne.numero();
        this.strategie = ligne.strategie();
        this.parametres = ligne.parametres();
        this.prioriteCode = ligne.prioriteCode();
        this.effetDu = ligne.effetDu();
        this.suggestionFr = ligne.suggestionFr();
        this.suggestionEn = ligne.suggestionEn();
        this.delaiRearmementJours = ligne.delaiRearmementJours();
        this.estActive = ligne.estActive();
        this.redigePar = ligne.redigePar();
        this.redigeLe = ligne.redigeLe();
        this.statut = ligne.statut();
        this.decidePar = ligne.decidePar();
        this.decideLe = ligne.decideLe();
        this.motifRefus = ligne.motifRefus();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, regleId, numero, strategie, parametres, prioriteCode, effetDu, suggestionFr, suggestionEn,
                delaiRearmementJours, estActive, redigePar, redigeLe, statut, decidePar, decideLe, motifRefus);
    }
}
