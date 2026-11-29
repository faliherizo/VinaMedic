package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entité JPA de {@code decision.chirurgie} (VM-11) : faits saisis, auteur, annulation, révision (ADR 0040). L'annulation s'écrit
 * par une écriture conditionnelle de l'adaptateur : l'entité n'est qu'insérée et lue.
 */
@Entity
@Table(schema = "decision", name = "chirurgie")
public class ChirurgieJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private UUID patientId;

    @Column(name = "type_code", nullable = false, updatable = false)
    private String typeCode;

    @Column(name = "incision_le", nullable = false, updatable = false)
    private LocalDateTime incisionLe;

    @Column(name = "fin_le", nullable = false, updatable = false)
    private LocalDateTime finLe;

    @Column(nullable = false, updatable = false)
    private String source;

    @Column(name = "saisie_par", nullable = false, updatable = false)
    private String saisiePar;

    @Column(name = "saisie_le", nullable = false, updatable = false)
    private Instant saisieLe;

    @Column(name = "annulee_le", updatable = false)
    private Instant annuleeLe;

    @Column(name = "annulee_par", updatable = false)
    private String annuleePar;

    @Column(name = "motif_annulation", updatable = false)
    private String motifAnnulation;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    protected ChirurgieJpa() {
    }

    /** Faits d'un cas : usager, type, heures locales, source. */
    public record Faits(UUID patientId, String typeCode, LocalDateTime incisionLe, LocalDateTime finLe, String source) {
    }

    /** Saisie, annulation (colonnes vides si le cas ne l'est pas) et révision. */
    public record Suivi(String saisiePar, Instant saisieLe, Instant annuleeLe, String annuleePar, String motifAnnulation,
                        long version, String modifiePar, Instant modifieLe) {
    }

    /** Ligne d'un cas : identité, faits, suivi. */
    public record Ligne(UUID id, UUID locataireId, Faits faits, Suivi suivi) {
    }

    public ChirurgieJpa(Ligne ligne) {
        this.id = ligne.id();
        this.locataireId = ligne.locataireId();
        this.patientId = ligne.faits().patientId();
        this.typeCode = ligne.faits().typeCode();
        this.incisionLe = ligne.faits().incisionLe();
        this.finLe = ligne.faits().finLe();
        this.source = ligne.faits().source();
        this.saisiePar = ligne.suivi().saisiePar();
        this.saisieLe = ligne.suivi().saisieLe();
        this.annuleeLe = ligne.suivi().annuleeLe();
        this.annuleePar = ligne.suivi().annuleePar();
        this.motifAnnulation = ligne.suivi().motifAnnulation();
        this.version = ligne.suivi().version();
        this.modifiePar = ligne.suivi().modifiePar();
        this.modifieLe = ligne.suivi().modifieLe();
    }

    public Ligne ligne() {
        return new Ligne(id, locataireId, new Faits(patientId, typeCode, incisionLe, finLe, source), new Suivi(saisiePar, saisieLe,
                annuleeLe, annuleePar, motifAnnulation, version, modifiePar, modifieLe));
    }
}
