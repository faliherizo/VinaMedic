package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.journal_acces} : ajout seul (ADR 0045) ; la lecture ne rend que les colonnes affichées. */
@Entity
@Table(schema = "identite", name = "journal_acces")
public class JournalAccesJpa {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "horodatage", nullable = false)
    private Instant horodatage;
    @Column(name = "nature", nullable = false)
    private String nature;
    @Column(name = "sujet")
    private String sujet;
    @Column(name = "methode")
    private String methode;
    @Column(name = "origine")
    private String origine;
    @Column(name = "detail")
    private String detail;
    @Column(name = "rang")
    private Long rang;
    @Column(name = "precedente")
    private String precedente;
    @Column(name = "empreinte")
    private String empreinte;

    protected JournalAccesJpa() {
    }

    /** Colonnes de la ligne, dans l'ordre de la table. */
    public record Valeurs(UUID id, UUID locataireId, Instant horodatage, String nature, String sujet, String methode, String origine, String detail) {
    }

    /** Maillon de la chaîne d'empreintes (VM-21). */
    public record Chainage(long rang, String precedente, String empreinte) {
    }

    public JournalAccesJpa(Valeurs valeurs, Chainage chainage) {
        this.rang = chainage.rang();
        this.precedente = chainage.precedente();
        this.empreinte = chainage.empreinte();
        this.id = valeurs.id();
        this.locataireId = valeurs.locataireId();
        this.horodatage = valeurs.horodatage();
        this.nature = valeurs.nature();
        this.sujet = valeurs.sujet();
        this.methode = valeurs.methode();
        this.origine = valeurs.origine();
        this.detail = valeurs.detail();
    }

    public Instant horodatage() {
        return horodatage;
    }

    public String nature() {
        return nature;
    }

    public String sujet() {
        return sujet;
    }

    public String methode() {
        return methode;
    }

    public String origine() {
        return origine;
    }

    public String detail() {
        return detail;
    }

    /** Rang dans la chaîne ; nul pour une entrée antérieure à la chaîne (VM-21). */
    public Long rang() {
        return rang;
    }

    public String precedente() {
        return precedente;
    }

    public String empreinte() {
        return empreinte;
    }
}
