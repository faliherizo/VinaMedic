package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/** Entité JPA de {@code laboratoire.parametres} : une ligne par tenant, clé = tenant. */
@Entity
@Table(schema = "laboratoire", name = "parametres")
public class ParametresLaboratoireJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "catalogue_specimens_id")
    private UUID catalogueSpecimensId;

    @Column(name = "catalogue_organismes_id")
    private UUID catalogueOrganismesId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "codes_observation", nullable = false)
    private String[] codesObservation;

    protected ParametresLaboratoireJpa() {
    }

    public ParametresLaboratoireJpa(ParametresLaboratoire parametres) {
        ParametresLaboratoire.Designation designation = parametres.designation();
        this.locataireId = parametres.locataire().valeur();
        this.catalogueSpecimensId = designation.specimens().map(CatalogueRef::valeur).orElse(null);
        this.catalogueOrganismesId = designation.organismes().map(CatalogueRef::valeur).orElse(null);
        this.codesObservation = designation.codes().codes().toArray(String[]::new);
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID catalogueSpecimensId() {
        return catalogueSpecimensId;
    }

    public UUID catalogueOrganismesId() {
        return catalogueOrganismesId;
    }

    public String[] codesObservation() {
        return codesObservation.clone();
    }
}
