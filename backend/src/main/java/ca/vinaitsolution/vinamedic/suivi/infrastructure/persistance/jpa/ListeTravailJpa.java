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

/**
 * Liste de travail ({@code suivi.liste_travail}, ADR 0009) : insérée par JPA ; le renommage est une mise à jour native conditionnelle
 * sur la version lue (ADR 0040), d'où l'entité immuable pour Hibernate.
 */
@Entity
@Immutable
@Table(schema = "suivi", name = "liste_travail")
@IdClass(ListeTravailJpa.Cle.class)
public class ListeTravailJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "nom", nullable = false)
    private String nom;

    @Column(name = "nature_portee", nullable = false)
    private String naturePortee;

    @Column(name = "unite_id")
    private UUID uniteId;

    @Column(name = "specialite_code")
    private String specialiteCode;

    @Column(name = "cree_par", nullable = false)
    private String creePar;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée (tenant, identifiant). */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Colonnes d'une liste. */
    public record Ligne(UUID locataireId, UUID id, String nom, String naturePortee, UUID uniteId, String specialiteCode,
                        Revision revision) {
    }

    /** Colonnes de révision : version, auteur de la version, instant. */
    public record Revision(long version, String modifiePar, Instant modifieLe) {
    }

    protected ListeTravailJpa() {
    }

    public ListeTravailJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.id = ligne.id();
        this.nom = ligne.nom();
        this.naturePortee = ligne.naturePortee();
        this.uniteId = ligne.uniteId();
        this.specialiteCode = ligne.specialiteCode();
        this.creePar = ligne.revision().modifiePar();
        this.creeLe = ligne.revision().modifieLe();
        this.version = ligne.revision().version();
        this.modifiePar = ligne.revision().modifiePar();
        this.modifieLe = ligne.revision().modifieLe();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, id, nom, naturePortee, uniteId, specialiteCode, new Revision(version, modifiePar, modifieLe));
    }
}
