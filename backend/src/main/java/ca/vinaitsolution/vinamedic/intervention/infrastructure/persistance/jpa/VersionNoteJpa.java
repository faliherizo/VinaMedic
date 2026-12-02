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

/** Version d'une note, en ajout seul (ADR 0054). */
@Entity
@Immutable
@Table(schema = "intervention", name = "version_note")
@IdClass(VersionNoteJpa.Cle.class)
public class VersionNoteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "note_id")
    private UUID noteId;

    @Id
    private int no;

    @Column(nullable = false)
    private String contenu;

    @Column(name = "redigee_par", nullable = false)
    private String redigeePar;

    @Column(name = "redigee_le", nullable = false)
    private Instant redigeeLe;

    protected VersionNoteJpa() {
    }

    /** Ligne d'une version : clé, contenu, rédaction. */
    public record Ligne(UUID locataireId, UUID noteId, int no, String contenu, String par, Instant le) {

        @Override
        public String toString() {
            return "Ligne[no=" + no + "]";
        }
    }

    /** Clé composée (tenant, note, rang). */
    public record Cle(UUID locataireId, UUID noteId, int no) implements Serializable {
    }

    public VersionNoteJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.noteId = ligne.noteId();
        this.no = ligne.no();
        this.contenu = ligne.contenu();
        this.redigeePar = ligne.par();
        this.redigeeLe = ligne.le();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, noteId, no, contenu, redigeePar, redigeeLe);
    }
}
