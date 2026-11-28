package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Ligne de {@code integration.quarantaine} : contenu chiffré d'un message en exception (VM-04, ADR 0042), jamais en clair. */
@Entity
@Table(schema = "integration", name = "quarantaine")
@IdClass(QuarantaineJpa.Cle.class)
public class QuarantaineJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "message_id")
    private UUID messageId;

    @Column(name = "contenu_chiffre", nullable = false)
    private String contenuChiffre;

    @Column(name = "conserve_le", nullable = false)
    private Instant conserveLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID messageId) implements Serializable {
    }

    protected QuarantaineJpa() {
    }

    public QuarantaineJpa(Cle cle, String contenuChiffre, Instant conserveLe) {
        this.locataireId = cle.locataireId();
        this.messageId = cle.messageId();
        this.contenuChiffre = contenuChiffre;
        this.conserveLe = conserveLe;
    }

    public String contenuChiffre() {
        return contenuChiffre;
    }
}
