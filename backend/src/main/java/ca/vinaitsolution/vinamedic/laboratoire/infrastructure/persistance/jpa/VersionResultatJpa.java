package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Ligne de {@code laboratoire.version_resultat} ; les organismes forment un tableau {@code uuid[]} (Hibernate 7 natif), ce qui
 * évite une collection imbriquée dans une collection d'éléments (ADR de ST-01 bis).
 */
@Embeddable
public class VersionResultatJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(nullable = false)
    private String statut;

    @Column(name = "sejour_id")
    private UUID sejourId;

    @Column(name = "type_specimen_id", nullable = false)
    private UUID typeSpecimenId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private UUID[] organismes;

    @Column(name = "preleve_le", nullable = false)
    private LocalDateTime preleveLe;

    @Column(name = "recu_le", nullable = false)
    private Instant recuLe;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String mesures;

    protected VersionResultatJpa() {
    }

    public VersionResultatJpa(UUID locataireId, VersionResultat version) {
        this.locataireId = locataireId;
        this.statut = version.statut().name();
        this.sejourId = version.sejour().map(SejourRef::valeur).orElse(null);
        this.typeSpecimenId = version.constats().specimen().valeur();
        this.organismes = version.constats().organismes().stream().map(ValeurRef::valeur).toArray(UUID[]::new);
        this.preleveLe = version.constats().preleveLe();
        this.recuLe = version.recuLe();
        this.mesures = MesuresJpa.ecrire(version.constats().mesures());
    }

    public String mesures() {
        return mesures;
    }

    public String statut() {
        return statut;
    }

    public UUID sejourId() {
        return sejourId;
    }

    public UUID typeSpecimenId() {
        return typeSpecimenId;
    }

    public UUID[] organismes() {
        return organismes.clone();
    }

    public LocalDateTime preleveLe() {
        return preleveLe;
    }

    public Instant recuLe() {
        return recuLe;
    }
}
