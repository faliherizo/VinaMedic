package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ValeurMesuree;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.util.UUID;

/** Ligne de {@code microbiologie.sensibilite}, dans l'ordre reçu ({@code rang}) : insérée une fois, jamais modifiée (ADR 0043). */
@Entity
@Immutable
@Table(schema = "microbiologie", name = "sensibilite")
@IdClass(SensibiliteJpa.Cle.class)
public class SensibiliteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "antibiogramme_id")
    private UUID antibiogrammeId;

    @Id
    @Column(name = "numero_version")
    private int numeroVersion;

    @Id
    @Column(name = "rang")
    private int rang;

    @Column(name = "antimicrobien_code", nullable = false)
    private String antimicrobienCode;

    @Column(nullable = false)
    private String interpretation;

    private String valeur;

    private String unite;

    private String methode;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID antibiogrammeId, int numeroVersion, int rang) implements Serializable {
    }

    /** Position de la ligne : antibiogramme, version et rang dans la version. */
    public record Position(UUID locataireId, UUID antibiogrammeId, int numeroVersion, int rang) {
    }

    protected SensibiliteJpa() {
    }

    public SensibiliteJpa(Position position, Sensibilite sensibilite) {
        this.locataireId = position.locataireId();
        this.antibiogrammeId = position.antibiogrammeId();
        this.numeroVersion = position.numeroVersion();
        this.rang = position.rang();
        this.antimicrobienCode = sensibilite.antimicrobien().valeur();
        this.interpretation = sensibilite.interpretation().name();
        this.valeur = sensibilite.valeur().map(ValeurMesuree::valeur).orElse(null);
        this.unite = sensibilite.unite().orElse(null);
        this.methode = sensibilite.methode().orElse(null);
    }

    public int numeroVersion() {
        return numeroVersion;
    }

    public String antimicrobienCode() {
        return antimicrobienCode;
    }

    public String interpretation() {
        return interpretation;
    }

    public String valeur() {
        return valeur;
    }

    public String unite() {
        return unite;
    }

    public String methode() {
        return methode;
    }
}
