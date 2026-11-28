package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Entité JPA de {@code laboratoire.resultat} et de ses versions ordonnées (ADR 0009). */
@Entity
@Table(schema = "laboratoire", name = "resultat")
public class ResultatJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private UUID patientId;

    @Column(name = "systeme_source", nullable = false, updatable = false)
    private String systemeSource;

    @Column(name = "identifiant_source", nullable = false, updatable = false)
    private String identifiantSource;

    @Column(name = "recu_le", nullable = false, updatable = false)
    private Instant recuLe;

    @ElementCollection
    @CollectionTable(schema = "laboratoire", name = "version_resultat", joinColumns = @JoinColumn(name = "resultat_id"))
    @OrderColumn(name = "rang")
    private List<VersionResultatJpa> versions = new ArrayList<>();

    protected ResultatJpa() {
    }

    /** Ligne du résultat et de ses versions, déjà converties par le mappeur de persistance. */
    public ResultatJpa(Resultat resultat, List<VersionResultatJpa> versions) {
        this.id = resultat.id().valeur();
        this.locataireId = resultat.locataire().valeur();
        this.patientId = resultat.rattachement().patient().valeur();
        this.systemeSource = resultat.rattachement().origine().systemeSource();
        this.identifiantSource = resultat.rattachement().origine().identifiant();
        this.recuLe = resultat.versions().getFirst().recuLe();
        this.versions = new ArrayList<>(versions);
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID patientId() {
        return patientId;
    }

    public String systemeSource() {
        return systemeSource;
    }

    public String identifiantSource() {
        return identifiantSource;
    }

    public List<VersionResultatJpa> versions() {
        return List.copyOf(versions);
    }
}
