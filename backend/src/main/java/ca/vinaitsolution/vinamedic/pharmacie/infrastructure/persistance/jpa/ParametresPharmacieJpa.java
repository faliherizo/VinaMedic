package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code pharmacie.parametres} : une ligne par tenant, clé = tenant. */
@Entity
@Table(schema = "pharmacie", name = "parametres")
public class ParametresPharmacieJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "catalogue_voies_id")
    private UUID catalogueVoiesId;

    @Column(name = "catalogue_unites_id")
    private UUID catalogueUnitesId;

    protected ParametresPharmacieJpa() {
    }

    public ParametresPharmacieJpa(ParametresPharmacie parametres) {
        ParametresPharmacie.Designation designation = parametres.designation();
        this.locataireId = parametres.locataire().valeur();
        this.catalogueVoiesId = designation.voies().map(CatalogueRef::valeur).orElse(null);
        this.catalogueUnitesId = designation.unites().map(CatalogueRef::valeur).orElse(null);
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
}
