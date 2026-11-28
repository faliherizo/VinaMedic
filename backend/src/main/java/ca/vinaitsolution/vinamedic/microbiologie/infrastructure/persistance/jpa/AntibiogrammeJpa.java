package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Ligne de {@code microbiologie.antibiogramme} : insérée une fois, jamais modifiée ni supprimée (ADR 0043). */
@Entity
@Immutable
@Table(schema = "microbiologie", name = "antibiogramme")
@IdClass(AntibiogrammeJpa.Cle.class)
public class AntibiogrammeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "resultat_id", nullable = false)
    private UUID resultatId;

    @Column(name = "systeme_source", nullable = false)
    private String systemeSource;

    @Column(name = "identifiant_source", nullable = false)
    private String identifiantSource;

    @Column(name = "numero_isolat", nullable = false)
    private String numeroIsolat;

    @Column(name = "installation_id", nullable = false)
    private UUID installationId;

    @Column(name = "recu_le", nullable = false)
    private Instant recuLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected AntibiogrammeJpa() {
    }

    public AntibiogrammeJpa(Antibiogramme antibiogramme) {
        Antibiogramme.Rattachement rattachement = antibiogramme.rattachement();
        this.locataireId = antibiogramme.locataire().valeur();
        this.id = antibiogramme.id().valeur();
        this.patientId = rattachement.patient().valeur();
        this.resultatId = rattachement.resultat().valeur();
        this.systemeSource = rattachement.origine().systemeSource();
        this.identifiantSource = rattachement.origine().identifiant();
        this.numeroIsolat = rattachement.isolat().valeur();
        this.installationId = rattachement.installation();
        this.recuLe = antibiogramme.versions().getFirst().recuLe();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public UUID patientId() {
        return patientId;
    }

    public UUID resultatId() {
        return resultatId;
    }

    public String systemeSource() {
        return systemeSource;
    }

    public String identifiantSource() {
        return identifiantSource;
    }

    public String numeroIsolat() {
        return numeroIsolat;
    }

    public UUID installationId() {
        return installationId;
    }
}
