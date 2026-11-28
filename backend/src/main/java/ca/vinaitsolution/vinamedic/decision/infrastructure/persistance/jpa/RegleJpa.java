package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code decision.regle} : identité, nom et révision (ADR 0040). La révision se met à jour par une écriture
 * conditionnelle de l'adaptateur : l'entité n'est qu'insérée et lue.
 */
@Entity
@Table(schema = "decision", name = "regle")
public class RegleJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(name = "libelle_fr", nullable = false, updatable = false)
    private String libelleFr;

    @Column(name = "libelle_en", updatable = false)
    private String libelleEn;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    protected RegleJpa() {
    }

    /** Ligne d'une règle à insérer : identité, nom, révision. */
    public record Ligne(UUID id, UUID locataireId, String code, String libelleFr, String libelleEn, long version,
                        String modifiePar, Instant modifieLe) {
    }

    public RegleJpa(Ligne ligne) {
        this.id = ligne.id();
        this.locataireId = ligne.locataireId();
        this.code = ligne.code();
        this.libelleFr = ligne.libelleFr();
        this.libelleEn = ligne.libelleEn();
        this.version = ligne.version();
        this.modifiePar = ligne.modifiePar();
        this.modifieLe = ligne.modifieLe();
    }

    public Ligne ligne() {
        return new Ligne(id, locataireId, code, libelleFr, libelleEn, version, modifiePar, modifieLe);
    }
}
