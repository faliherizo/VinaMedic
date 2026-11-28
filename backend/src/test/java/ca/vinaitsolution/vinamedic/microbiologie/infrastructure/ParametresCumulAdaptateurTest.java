package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.ParametresCumulContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des paramètres de l'antibiogramme cumulé contre Spring Data JPA et PostgreSQL réel (rôle soumis à la RLS), plus ce que
 * seul l'adaptateur réel peut montrer : la version prise par une écriture concurrente, l'ajout seul imposé par la base.
 */
class ParametresCumulAdaptateurTest extends IntegrationPostgres implements ParametresCumulContrat {

    @Autowired
    private ParametresCumulRepository parametres;

    @Override
    public ParametresCumulRepository parametres() {
        return parametres;
    }

    @Test
    void doitRefuserSansAuteurLaVersionPriseEntreLaLectureEtLEcriture() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresCumul premiers = parametres.charger(locataire);
        premiers.redefinir(new ParametresCumul.Definition(new SeuilIsolats(10), Set.of()),
                new Modification(VersionAgregat.INITIALE, new Acteur("alice"), LE));
        parametres.enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresCumul concurrents = new ParametresCumul(locataire, new ParametresCumul.Definition(new SeuilIsolats(5), Set.of()),
                new Revision(new VersionAgregat(1), Optional.of(new Acteur("bruno")), LE));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres.enregistrer(concurrents, new VersionAgregat(1)))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).isEmpty());
    }

    @Test
    void doitRefuserLaReecritureDUneVersionMemeAuProprietaire() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresCumul premiers = parametres.charger(locataire);
        premiers.redefinir(new ParametresCumul.Definition(new SeuilIsolats(10), Set.of()),
                new Modification(VersionAgregat.INITIALE, new Acteur("alice"), LE));
        parametres.enregistrer(premiers, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(
                        "UPDATE microbiologie.parametres_cumul SET seuil_minimal = 1 WHERE locataire_id = :locataire")
                .param("locataire", locataire.valeur()).update()).havingRootCause().withMessageContaining("ajout seul");
    }
}
