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

/** Signature d'une version de note, en ajout seul (ADR 0054). */
@Entity
@Immutable
@Table(schema = "intervention", name = "signature_note")
@IdClass(SignatureNoteJpa.Cle.class)
public class SignatureNoteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "note_id")
    private UUID noteId;

    @Id
    @Column(name = "version_no")
    private int versionNo;

    @Column(nullable = false)
    private String signataire;

    @Column(name = "signee_le", nullable = false)
    private Instant signeeLe;

    @Column(nullable = false)
    private String empreinte;

    @Column(nullable = false)
    private String sceau;

    @Column(nullable = false)
    private String algorithme;

    @Column(nullable = false)
    private String cle;

    protected SignatureNoteJpa() {
    }

    /** Ligne d'une signature : clé, signataire, instant, scellé. */
    public record Ligne(UUID locataireId, UUID noteId, int versionNo, String signataire, Instant le, Scellee scellee) {
    }

    /** Empreinte, sceau, algorithme et clé. */
    public record Scellee(String empreinte, String sceau, String algorithme, String cle) {
    }

    /** Clé composée (tenant, note, version signée). */
    public record Cle(UUID locataireId, UUID noteId, int versionNo) implements Serializable {
    }

    public SignatureNoteJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.noteId = ligne.noteId();
        this.versionNo = ligne.versionNo();
        this.signataire = ligne.signataire();
        this.signeeLe = ligne.le();
        this.empreinte = ligne.scellee().empreinte();
        this.sceau = ligne.scellee().sceau();
        this.algorithme = ligne.scellee().algorithme();
        this.cle = ligne.scellee().cle();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, noteId, versionNo, signataire, signeeLe, new Scellee(empreinte, sceau, algorithme, cle));
    }
}
