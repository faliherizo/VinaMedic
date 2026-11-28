package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code decision.alerte} : insérée à l'émission ; ses changements d'état sont des écritures conditionnelles sur
 * la version lue, faites par l'adaptateur (ADR 0040).
 */
@Entity
@Table(schema = "decision", name = "alerte")
public class AlerteJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private UUID patientId;

    @Column(name = "regle_id", nullable = false, updatable = false)
    private UUID regleId;

    @Column(name = "version_regle", nullable = false, updatable = false)
    private int versionRegle;

    @Column(nullable = false, updatable = false)
    private String strategie;

    @Column(nullable = false, updatable = false)
    private String nature;

    @Column(name = "priorite_code", nullable = false, updatable = false)
    private String prioriteCode;

    @Column(name = "priorite_rang", nullable = false, updatable = false)
    private int prioriteRang;

    @Column(nullable = false, updatable = false)
    private String etat;

    @Column(name = "reportee_au", updatable = false)
    private LocalDate reporteeAu;

    @Column(name = "motif_code", nullable = false, updatable = false)
    private String motifCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "motif_arguments", nullable = false, updatable = false)
    private String motifArguments;

    @Column(name = "suggestion_fr", nullable = false, updatable = false)
    private String suggestionFr;

    @Column(name = "suggestion_en", updatable = false)
    private String suggestionEn;

    @Column(name = "nouvelle_du", nullable = false, updatable = false)
    private LocalDate nouvelleDu;

    @Column(name = "close_du", updatable = false)
    private LocalDate closeDu;

    @Column(name = "emise_le", nullable = false, updatable = false)
    private Instant emiseLe;

    @Column(name = "constate_le", nullable = false, updatable = false)
    private Instant constateLe;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    /** Contenu d'une ligne d'alerte. */
    public record Ligne(UUID id, UUID locataireId, UUID patientId, UUID regleId, int versionRegle, String strategie, String nature,
                        String prioriteCode, int prioriteRang, String etat, LocalDate reporteeAu, String motifCode,
                        String motifArguments, String suggestionFr, String suggestionEn, LocalDate nouvelleDu, LocalDate closeDu,
                        Instant emiseLe, Instant constateLe, long version, String modifiePar, Instant modifieLe) {
    }

    protected AlerteJpa() {
    }

    public AlerteJpa(Ligne ligne) {
        this.id = ligne.id();
        this.locataireId = ligne.locataireId();
        this.patientId = ligne.patientId();
        this.regleId = ligne.regleId();
        this.versionRegle = ligne.versionRegle();
        this.strategie = ligne.strategie();
        this.nature = ligne.nature();
        this.prioriteCode = ligne.prioriteCode();
        this.prioriteRang = ligne.prioriteRang();
        this.etat = ligne.etat();
        this.reporteeAu = ligne.reporteeAu();
        this.motifCode = ligne.motifCode();
        this.motifArguments = ligne.motifArguments();
        this.suggestionFr = ligne.suggestionFr();
        this.suggestionEn = ligne.suggestionEn();
        this.nouvelleDu = ligne.nouvelleDu();
        this.closeDu = ligne.closeDu();
        this.emiseLe = ligne.emiseLe();
        this.constateLe = ligne.constateLe();
        this.version = ligne.version();
        this.modifiePar = ligne.modifiePar();
        this.modifieLe = ligne.modifieLe();
    }

    public Ligne ligne() {
        return new Ligne(id, locataireId, patientId, regleId, versionRegle, strategie, nature, prioriteCode, prioriteRang, etat,
                reporteeAu, motifCode, motifArguments, suggestionFr, suggestionEn, nouvelleDu, closeDu, emiseLe, constateLe, version,
                modifiePar, modifieLe);
    }
}
