package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Suivi d'un usager ({@code suivi.suivi_usager}) : inséré par JPA, transféré par une mise à jour native conditionnelle (ADR 0040). */
@Entity
@Immutable
@Table(schema = "suivi", name = "suivi_usager")
@IdClass(SuiviUsagerJpa.Cle.class)
public class SuiviUsagerJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "patient_id")
    private UUID patientId;

    @Column(name = "responsable", nullable = false)
    private String responsable;

    @Column(name = "depuis", nullable = false)
    private Instant depuis;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée (tenant, usager). */
    public record Cle(UUID locataireId, UUID patientId) implements Serializable {
    }

    /** Colonnes d'un suivi. */
    public record Ligne(UUID locataireId, UUID patientId, String responsable, Instant depuis, ListeTravailJpa.Revision revision) {
    }

    protected SuiviUsagerJpa() {
    }

    public SuiviUsagerJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.patientId = ligne.patientId();
        this.responsable = ligne.responsable();
        this.depuis = ligne.depuis();
        this.version = ligne.revision().version();
        this.modifiePar = ligne.revision().modifiePar();
        this.modifieLe = ligne.revision().modifieLe();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, patientId, responsable, depuis, new ListeTravailJpa.Revision(version, modifiePar, modifieLe));
    }
}
