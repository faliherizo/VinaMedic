package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Modèle de note enregistré (VM-13) : inséré par JPA, modifié par l'écriture conditionnelle de {@code NotesSql}. */
@Entity
@Immutable
@Table(schema = "intervention", name = "modele_note")
@IdClass(ModeleNoteJpa.Cle.class)
public class ModeleNoteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false)
    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String libelles;

    @Column(name = "type_document", nullable = false)
    private String typeDocument;

    @Column(nullable = false)
    private String corps;

    @Column(name = "est_actif", nullable = false)
    private boolean estActif;

    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected ModeleNoteJpa() {
    }

    /** Ligne d'un modèle : clé, code, définition (libellés en JSON), révision. */
    public record Ligne(UUID locataireId, UUID id, String code, Definition definition, Revision revision) {
    }

    /** Libellés (JSON), type de document, corps, activation. */
    public record Definition(String libelles, String typeDocument, String corps, boolean estActif) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    /** Clé composée (tenant, modèle). */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    public ModeleNoteJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.id = ligne.id();
        this.code = ligne.code();
        this.libelles = ligne.definition().libelles();
        this.typeDocument = ligne.definition().typeDocument();
        this.corps = ligne.definition().corps();
        this.estActif = ligne.definition().estActif();
        this.version = ligne.revision().version();
        this.modifiePar = ligne.revision().par();
        this.modifieLe = ligne.revision().le();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, id, code, new Definition(libelles, typeDocument, corps, estActif), new Revision(version, modifiePar,
                modifieLe));
    }
}
