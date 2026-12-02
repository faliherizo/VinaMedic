package ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.jpa;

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

/** Modèle de rapport enregistré (VM-15) : inséré par JPA, modifié par l'écriture conditionnelle de {@code ModeleRapportSql}. */
@Entity
@Immutable
@Table(schema = "rapport", name = "modele_rapport")
@IdClass(ModeleRapportJpa.Cle.class)
public class ModeleRapportJpa {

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

    @Column(nullable = false)
    private String type;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String criteres;

    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected ModeleRapportJpa() {
    }

    /** Ligne : clé, code, libellés et critères (JSON), type, révision. */
    public record Ligne(UUID locataireId, UUID id, String code, Contenu contenu, Revision revision) {
    }

    /** Libellés (JSON), type, critères (JSON). */
    public record Contenu(String libelles, String type, String criteres) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    /** Clé composée (tenant, modèle). */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    public ModeleRapportJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.id = ligne.id();
        this.code = ligne.code();
        this.libelles = ligne.contenu().libelles();
        this.type = ligne.contenu().type();
        this.criteres = ligne.contenu().criteres();
        this.version = ligne.revision().version();
        this.modifiePar = ligne.revision().par();
        this.modifieLe = ligne.revision().le();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, id, code, new Contenu(libelles, type, criteres), new Revision(version, modifiePar, modifieLe));
    }
}
