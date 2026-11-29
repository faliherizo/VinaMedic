package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code intervention.intervention} : identité, projection de l'historique et révision (ADR 0040, ADR 0051). La
 * projection et la révision se mettent à jour par une écriture conditionnelle de l'adaptateur : l'entité n'est qu'insérée et lue.
 */
@Entity
@Table(schema = "intervention", name = "intervention")
@IdClass(InterventionJpa.Cle.class)
public class InterventionJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private UUID patientId;

    @Column(name = "alerte_id", updatable = false)
    private UUID alerteId;

    @Column(nullable = false, updatable = false)
    private LocalDate du;

    @Column(name = "type_code", nullable = false, updatable = false)
    private String typeCode;

    @Column(name = "resultat_code", updatable = false)
    private String resultatCode;

    @Column(nullable = false, updatable = false)
    private String recommandation;

    @Column(name = "dernier_suivi_du", updatable = false)
    private LocalDate dernierSuiviDu;

    @Column(nullable = false, updatable = false)
    private int entrees;

    @Column(name = "consignee_le", nullable = false, updatable = false)
    private Instant consigneeLe;

    @Column(name = "consignee_par", nullable = false, updatable = false)
    private String consigneePar;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    protected InterventionJpa() {
    }

    /** Identité de la ligne. */
    public record Identite(UUID locataireId, UUID id, UUID patientId, UUID alerteId, LocalDate du) {
    }

    /** Projection de l'historique. */
    public record Etat(String typeCode, String resultatCode, String recommandation, LocalDate dernierSuiviDu, int entrees) {
    }

    /** Consignation et révision. */
    public record Revision(Instant consigneeLe, String consigneePar, long version, String modifiePar, Instant modifieLe) {
    }

    /** Clé composée (tenant, identifiant). */
    public record Cle(UUID locataireId, UUID id) implements Serializable {

        public Cle() {
            this(null, null);
        }
    }

    public InterventionJpa(Identite identite, Etat etat, Revision revision) {
        this.locataireId = identite.locataireId();
        this.id = identite.id();
        this.patientId = identite.patientId();
        this.alerteId = identite.alerteId();
        this.du = identite.du();
        this.typeCode = etat.typeCode();
        this.resultatCode = etat.resultatCode();
        this.recommandation = etat.recommandation();
        this.dernierSuiviDu = etat.dernierSuiviDu();
        this.entrees = etat.entrees();
        this.consigneeLe = revision.consigneeLe();
        this.consigneePar = revision.consigneePar();
        this.version = revision.version();
        this.modifiePar = revision.modifiePar();
        this.modifieLe = revision.modifieLe();
    }

    public Identite identite() {
        return new Identite(locataireId, id, patientId, alerteId, du);
    }

    public Revision revision() {
        return new Revision(consigneeLe, consigneePar, version, modifiePar, modifieLe);
    }
}
