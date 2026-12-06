package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Entité JPA de {@code parcours.sejour} et de ses mouvements ordonnés (ADR 0009) ; {@code sorti_le} et {@code annule_le} : projections calculées. */
@Entity
@Table(schema = "parcours", name = "sejour")
public class SejourJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private UUID patientId;

    @Column(name = "installation_id", nullable = false, updatable = false)
    private UUID installationId;

    @Column(name = "numero_visite", nullable = false, updatable = false)
    private String numeroVisite;

    @Column(name = "admis_le", nullable = false, updatable = false)
    private LocalDateTime admisLe;

    @Column(name = "sorti_le")
    private LocalDateTime sortiLe;
    /** VM-20 : projection de l'annulation de l'admission (A11) ; un séjour annulé est exclu des lectures. */
    @Column(name = "annule_le")
    private LocalDateTime annuleLe;

    @Embedded
    private ContexteCliniqueJpa clinique;

    @Column(name = "sexe_systeme")
    private String sexeSysteme;

    @Column(name = "sexe_code")
    private String sexeCode;

    @Column(name = "age_admission")
    private Integer ageAdmission;

    @ElementCollection
    @CollectionTable(schema = "parcours", name = "mouvement", joinColumns = @JoinColumn(name = "sejour_id"))
    @OrderColumn(name = "rang")
    private List<MouvementJpa> mouvements = new ArrayList<>();

    protected SejourJpa() {
    }

    public SejourJpa(Sejour sejour, ContexteCliniqueJpa clinique) {
        this.id = sejour.id().valeur();
        this.locataireId = sejour.locataire().valeur();
        this.patientId = sejour.contexte().patient().valeur();
        this.installationId = sejour.contexte().installation().valeur();
        this.numeroVisite = sejour.contexte().numero().valeur();
        this.admisLe = sejour.historique().mouvements().getFirst().debut();
        this.sortiLe = sejour.sortie().orElse(null);
        this.annuleLe = sejour.historique().mouvements().getFirst().annuleLe().orElse(null);
        this.clinique = clinique;
        this.sexeSysteme = sejour.profil().sexe().map(CodeSource::systeme).orElse(null);
        this.sexeCode = sejour.profil().sexe().map(CodeSource::code).orElse(null);
        this.ageAdmission = sejour.profil().age().orElse(null);
        this.mouvements = new ArrayList<>(sejour.historique().mouvements().stream()
                .map(mouvement -> new MouvementJpa(locataireId, mouvement)).toList());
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

    public UUID installationId() {
        return installationId;
    }

    public String numeroVisite() {
        return numeroVisite;
    }

    public LocalDateTime admisLe() {
        return admisLe;
    }

    public ContexteCliniqueJpa clinique() {
        return clinique;
    }

    public String sexeSysteme() {
        return sexeSysteme;
    }

    public String sexeCode() {
        return sexeCode;
    }

    public Integer ageAdmission() {
        return ageAdmission;
    }

    public List<MouvementJpa> mouvements() {
        return mouvements;
    }
}
