package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code pharmacie.parametres} : une ligne par tenant, clé = tenant, révision comprise (ADR 0040). Créée vide par
 * l'adaptateur puis mise à jour par écriture conditionnelle sur la version lue : l'entité n'est que lue.
 */
@Entity
@Table(schema = "pharmacie", name = "parametres")
public class ParametresPharmacieJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "catalogue_voies_id", updatable = false)
    private UUID catalogueVoiesId;

    @Column(name = "catalogue_unites_id", updatable = false)
    private UUID catalogueUnitesId;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    protected ParametresPharmacieJpa() {
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID catalogueVoiesId() {
        return catalogueVoiesId;
    }

    public UUID catalogueUnitesId() {
        return catalogueUnitesId;
    }

    public long version() {
        return version;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
