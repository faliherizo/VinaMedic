package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/** Rapport d'un lot de migration (ST-10) ; rejets par cause en JSON. */
@Entity
@Table(schema = "integration", name = "lot_migration")
public class LotMigrationJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false, updatable = false)
    private String connecteur;

    @Column(name = "charge_le", nullable = false, updatable = false)
    private Instant chargeLe;

    @Column(nullable = false, updatable = false)
    private int traites;

    @Column(name = "sans_effet", nullable = false, updatable = false)
    private int sansEffet;

    @Column(nullable = false, updatable = false)
    private int doublons;

    @Column(nullable = false, updatable = false)
    private int rejetes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String causes;

    protected LotMigrationJpa() {
    }

    public LotMigrationJpa(UUID id, UUID locataireId, Chargement chargement, Bilan bilan) {
        this.id = id;
        this.locataireId = locataireId;
        this.connecteur = chargement.connecteur();
        this.chargeLe = chargement.le();
        this.traites = bilan.traites();
        this.sansEffet = bilan.sansEffet();
        this.doublons = bilan.doublons();
        this.rejetes = bilan.rejetes();
        this.causes = bilan.causes();
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Chargement chargement() {
        return new Chargement(connecteur, chargeLe);
    }

    public Bilan bilan() {
        return new Bilan(traites, sansEffet, doublons, rejetes, causes);
    }

    /** Connecteur et moment du chargement. */
    public record Chargement(String connecteur, Instant le) {
    }

    /** Volumes et causes de rejet (JSON). */
    public record Bilan(int traites, int sansEffet, int doublons, int rejetes, String causes) {
    }
}
