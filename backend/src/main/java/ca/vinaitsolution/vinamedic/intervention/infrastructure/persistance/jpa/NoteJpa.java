package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Note évolutive enregistrée (VM-13) : insérée par JPA ; révision et compte de versions avancés par {@code NotesSql}. */
@Entity
@Immutable
@Table(schema = "intervention", name = "note")
@IdClass(NoteJpa.Cle.class)
public class NoteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "intervention_id", nullable = false)
    private UUID interventionId;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "modele_id", nullable = false)
    private UUID modeleId;

    @Column(name = "type_document", nullable = false)
    private String typeDocument;

    private int versions;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected NoteJpa() {
    }

    /** Ligne d'une note : clé, rattachements, compte de versions, création et révision. */
    public record Ligne(UUID locataireId, UUID id, Rattachement rattachement, int versions, Instant creeLe,
                        ModeleNoteJpa.Revision revision) {
    }

    /** Intervention, usager, modèle et type de document. */
    public record Rattachement(UUID interventionId, UUID patientId, UUID modeleId, String typeDocument) {
    }

    /** Clé composée (tenant, note). */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    public NoteJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.id = ligne.id();
        this.interventionId = ligne.rattachement().interventionId();
        this.patientId = ligne.rattachement().patientId();
        this.modeleId = ligne.rattachement().modeleId();
        this.typeDocument = ligne.rattachement().typeDocument();
        this.versions = ligne.versions();
        this.creeLe = ligne.creeLe();
        this.version = ligne.revision().version();
        this.modifiePar = ligne.revision().par();
        this.modifieLe = ligne.revision().le();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, id, new Rattachement(interventionId, patientId, modeleId, typeDocument), versions, creeLe,
                new ModeleNoteJpa.Revision(version, modifiePar, modifieLe));
    }
}
