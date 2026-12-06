package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescripteur;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DoseAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.SejourRef;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Ligne de {@code pharmacie.administration} : insérée une fois, jamais modifiée ni supprimée (ADR 0042). */
@Entity
@Immutable
@Table(schema = "pharmacie", name = "administration")
@IdClass(AdministrationJpa.Cle.class)
public class AdministrationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "sejour_id")
    private UUID sejourId;

    @Column(nullable = false)
    private String connecteur;

    @Column(name = "systeme_source", nullable = false)
    private String systemeSource;

    @Column(name = "identifiant_source", nullable = false)
    private String identifiantSource;

    @Column(nullable = false)
    private String controle;

    @Column(nullable = false)
    private String action;

    @Column(name = "cloture_id")
    private UUID clotureId;

    @Column(name = "antimicrobien_id", nullable = false)
    private UUID antimicrobienId;

    @Column(name = "antimicrobien_code", nullable = false)
    private String antimicrobienCode;

    @Column(nullable = false, precision = 11, scale = 4)
    private BigDecimal quantite;

    @Column(nullable = false)
    private String unite;

    @Column(nullable = false)
    private String voie;

    @Column(name = "administree_le", nullable = false)
    private LocalDateTime administreeLe;

    @Column(nullable = false)
    private LocalDate jour;

    private String frequence;

    @Column(name = "ordonnance_source")
    private String ordonnanceSource;

    @Column(name = "prescripteur_source")
    private String prescripteurSource;

    @Column(name = "prescripteur_nom")
    private String prescripteurNom;

    @Column(name = "recue_le", nullable = false)
    private Instant recueLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected AdministrationJpa() {
    }

    public AdministrationJpa(Administration administration) {
        this.locataireId = administration.locataire().valeur();
        this.id = administration.id().valeur();
        this.connecteur = administration.origine().cle().connecteur();
        this.systemeSource = administration.origine().systemeSource();
        this.identifiantSource = administration.origine().cle().identifiant();
        this.controle = administration.origine().controle();
        this.action = administration.action().name();
        this.clotureId = administration.cloture().map(AdministrationId::valeur).orElse(null);
        this.recueLe = administration.recueLe();
        this.jour = administration.jour();
        decrire(administration.faits());
    }

    private void decrire(Administration.Faits faits) {
        DoseAdministree dose = faits.dose();
        this.patientId = faits.patient().valeur();
        this.sejourId = faits.sejour().map(SejourRef::valeur).orElse(null);
        this.antimicrobienId = dose.antimicrobien().valeur();
        this.antimicrobienCode = dose.code().valeur();
        this.quantite = dose.quantite().valeur();
        this.unite = dose.unite().code();
        this.voie = dose.voie().code();
        this.administreeLe = faits.administreeLe();
        this.frequence = faits.prescription().frequence().orElse(null);
        this.ordonnanceSource = faits.prescription().ordonnance().orElse(null);
        this.prescripteurSource = faits.prescription().prescripteur().map(Prescripteur::identifiant).orElse(null);
        this.prescripteurNom = faits.prescription().prescripteur().flatMap(Prescripteur::nom).orElse(null);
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

    public UUID sejourId() {
        return sejourId;
    }

    public String connecteur() {
        return connecteur;
    }

    public String systemeSource() {
        return systemeSource;
    }

    public String identifiantSource() {
        return identifiantSource;
    }

    public String controle() {
        return controle;
    }

    public String action() {
        return action;
    }

    public UUID clotureId() {
        return clotureId;
    }

    public UUID antimicrobienId() {
        return antimicrobienId;
    }

    public String antimicrobienCode() {
        return antimicrobienCode;
    }

    public BigDecimal quantite() {
        return quantite;
    }

    public String unite() {
        return unite;
    }

    public String voie() {
        return voie;
    }

    public LocalDateTime administreeLe() {
        return administreeLe;
    }

    public String frequence() {
        return frequence;
    }

    public String ordonnanceSource() {
        return ordonnanceSource;
    }

    public String prescripteurSource() {
        return prescripteurSource;
    }

    public String prescripteurNom() {
        return prescripteurNom;
    }

    public Instant recueLe() {
        return recueLe;
    }
}
