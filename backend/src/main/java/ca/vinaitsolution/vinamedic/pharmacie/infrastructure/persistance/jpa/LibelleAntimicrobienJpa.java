package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.UUID;

/** Ligne de {@code pharmacie.libelle_antimicrobien} : un libellé par langue, le tenant répété pour la RLS. */
@Embeddable
public class LibelleAntimicrobienJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(nullable = false)
    private String langue;

    @Column(nullable = false)
    private String libelle;

    protected LibelleAntimicrobienJpa() {
    }

    public LibelleAntimicrobienJpa(UUID locataireId, String langue, String libelle) {
        this.locataireId = locataireId;
        this.langue = langue;
        this.libelle = libelle;
    }

    public String langue() {
        return langue;
    }

    public String libelle() {
        return libelle;
    }
}
