package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * VM-11 CA-7 : cas chirurgicaux immuables, vérifiés dans le catalogue PostgreSQL (ADR 0041) : le rôle applicatif ne modifie que
 * les colonnes de l'annulation et ne supprime rien ; hors portée plateforme, même le propriétaire ne réécrit pas les faits saisis,
 * ne supprime pas un cas et n'annule qu'une fois.
 */
class HistoriqueProphylaxieAjoutSeulTest extends IntegrationPostgres {

    @Autowired
    private ChirurgieRepository chirurgies;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    private Chirurgie saisie() {
        Chirurgie chirurgie = ProphylaxieFabrique.chirurgie(locataire, new PatientRef(UUID.randomUUID()));
        chirurgies.ajouter(chirurgie);
        return chirurgie;
    }

    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({"DELETE,false", "TRUNCATE,false", "INSERT,true", "SELECT,true"})
    void doitLimiterLesDroitsDuRoleApplicatif(String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql("SELECT has_table_privilege(:role, 'decision.chirurgie', :privilege)")
                .param("role", ROLE_APPLICATION).param("privilege", privilege).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0} : {1}")
    @CsvSource({"type_code,false", "incision_le,false", "patient_id,false", "annulee_le,true", "motif_annulation,true",
            "version,true"})
    void doitLimiterLesColonnesModifiables(String colonne, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql("SELECT has_column_privilege(:role, 'decision.chirurgie', :colonne, 'UPDATE')")
                .param("role", ROLE_APPLICATION).param("colonne", colonne).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "réécriture du type|UPDATE decision.chirurgie SET type_code = 'AUTRE' WHERE id = :id",
            "annulation qui déplace l'incision|UPDATE decision.chirurgie SET annulee_le = now(), annulee_par = 'x', "
                    + "motif_annulation = 'x', incision_le = incision_le - INTERVAL '1 hour' WHERE id = :id",
            "suppression d'un cas|DELETE FROM decision.chirurgie WHERE id = :id"})
    void doitRefuserAuProprietaireToutReecritureDUnCas(String cas, String reecriture) {
        // Arrange
        Chirurgie chirurgie = saisie();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql(reecriture).param("id", chirurgie.id().valeur()).update())
                .hasStackTraceContaining("immuable");
    }

    @Test
    void doitAdmettreUneSeuleAnnulation() {
        // Arrange
        Chirurgie chirurgie = saisie();
        String annulation = "UPDATE decision.chirurgie SET annulee_le = now(), annulee_par = 'x', motif_annulation = 'x', "
                + "version = version + 1 WHERE id = :id";

        // Act
        int annulees = proprietaire().sql(annulation).param("id", chirurgie.id().valeur()).update();

        // Assert
        assertThat(annulees).isEqualTo(1);
        assertThatThrownBy(() -> proprietaire().sql(annulation).param("id", chirurgie.id().valeur()).update())
                .hasStackTraceContaining("immuable");
    }
}
