package ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CodeCatalogueDejaUtilise;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.ValeurCatalogueId;
import ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.mappeur.CatalogueLigneMappeur;
import ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.sql.CatalogueSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.Optional;

/** La clé étrangère composite (tenant, catalogue) interdit de rattacher une valeur au catalogue d'un autre tenant. */
@Repository
public class ValeurCatalogueRepositoryAdaptateur implements ValeurCatalogueRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final CatalogueLigneMappeur lignes;

    public ValeurCatalogueRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee, CatalogueLigneMappeur lignes) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @Transactional
    public void ajouter(ValeurCatalogue valeur) {
        portee.appliquer(valeur.locataire());
        try {
            jdbc.sql(CatalogueSql.INSERTION_VALEUR).param("locataire", valeur.locataire().valeur())
                    .param("id", valeur.id().valeur()).param("catalogue", valeur.identite().catalogue().valeur())
                    .param("code", valeur.identite().code().valeur())
                    .param("libelles", lignes.libelles(valeur.presentation().libelles()))
                    .param("ordre", valeur.presentation().ordre().valeur())
                    .param("effetDu", valeur.periode().effetDu())
                    .param("effetAu", valeur.periode().effetAu().orElse(null), Types.DATE)
                    .param("estSuspendue", valeur.estSuspendue())
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeCatalogueDejaUtilise(CodeCatalogueDejaUtilise.VALEUR);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(ValeurCatalogue valeur) {
        portee.appliquer(valeur.locataire());
        jdbc.sql(CatalogueSql.MISE_A_JOUR_VALEUR)
                .param("libelles", lignes.libelles(valeur.presentation().libelles()))
                .param("ordre", valeur.presentation().ordre().valeur())
                .param("effetAu", valeur.periode().effetAu().orElse(null), Types.DATE)
                .param("estSuspendue", valeur.estSuspendue())
                .param("locataire", valeur.locataire().valeur()).param("id", valeur.id().valeur())
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ValeurCatalogue> charger(LocataireId locataire, ValeurCatalogueId id) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.VALEUR).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> lignes.valeur(ligne)).optional();
    }
}
