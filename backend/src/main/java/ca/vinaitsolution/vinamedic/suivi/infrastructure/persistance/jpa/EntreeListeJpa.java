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
 * Entrée d'une liste ({@code suivi.entree_liste}) : insérée par JPA, modifiée par une mise à jour native conditionnelle (ADR 0040).
 * L'annotation n'apparaît dans aucun {@code toString}.
 */
@Entity
@Immutable
@Table(schema = "suivi", name = "entree_liste")
@IdClass(EntreeListeJpa.Cle.class)
public class EntreeListeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "liste_id")
    private UUID listeId;

    @Id
    @Column(name = "patient_id")
    private UUID patientId;

    @Column(name = "est_retiree", nullable = false)
    private boolean estRetiree;

    @Column(name = "annotation")
    private String annotation;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée (tenant, liste, usager). */
    public record Cle(UUID locataireId, UUID listeId, UUID patientId) implements Serializable {
    }

    /** Colonnes d'une entrée. */
    public record Ligne(UUID locataireId, UUID listeId, UUID patientId, boolean estRetiree, String annotation,
                        ListeTravailJpa.Revision revision) {

        @Override
        public String toString() {
            return "Ligne[listeId=" + listeId + ", patientId=" + patientId + ", annotation=***]";
        }
    }

    protected EntreeListeJpa() {
    }

    public EntreeListeJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.listeId = ligne.listeId();
        this.patientId = ligne.patientId();
        this.estRetiree = ligne.estRetiree();
        this.annotation = ligne.annotation();
        this.creeLe = ligne.revision().modifieLe();
        this.version = ligne.revision().version();
        this.modifiePar = ligne.revision().modifiePar();
        this.modifieLe = ligne.revision().modifieLe();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, listeId, patientId, estRetiree, annotation,
                new ListeTravailJpa.Revision(version, modifiePar, modifieLe));
    }
}
