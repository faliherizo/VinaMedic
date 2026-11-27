package ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CodeCatalogueDejaUtilise;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.mappeur.CatalogueLigneMappeur;
import ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.sql.CatalogueSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class CatalogueRepositoryAdaptateur implements CatalogueRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final CatalogueLigneMappeur lignes;

    public CatalogueRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee, CatalogueLigneMappeur lignes) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @Transactional
    public void ajouter(Catalogue catalogue) {
        portee.appliquer(catalogue.locataire());
        try {
            jdbc.sql(CatalogueSql.INSERTION_CATALOGUE).param("locataire", catalogue.locataire().valeur())
                    .param("id", catalogue.id().valeur()).param("code", catalogue.code().valeur())
                    .param("libelles", lignes.libelles(catalogue.libelles()))
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeCatalogueDejaUtilise(CodeCatalogueDejaUtilise.CATALOGUE);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Catalogue catalogue) {
        portee.appliquer(catalogue.locataire());
        jdbc.sql(CatalogueSql.MISE_A_JOUR_CATALOGUE).param("libelles", lignes.libelles(catalogue.libelles()))
                .param("locataire", catalogue.locataire().valeur()).param("id", catalogue.id().valeur())
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Catalogue> charger(LocataireId locataire, CatalogueId id) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.CATALOGUE).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> lignes.catalogue(ligne)).optional();
    }
}
