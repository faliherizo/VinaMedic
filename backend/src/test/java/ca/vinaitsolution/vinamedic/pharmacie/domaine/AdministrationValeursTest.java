package ca.vinaitsolution.vinamedic.pharmacie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AdministrationRefusee;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HistoriqueIncoherent;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.UsagerIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescripteur;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescription;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteAdministree;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Objets valeur et refus des administrations (VM-04) : bornes, champs nommés, codes stables. */
class AdministrationValeursTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"4.5000,4.5", "100,100", "1E+2,100", "0.0001,0.0001", "9999999.9999,9999999.9999"})
    void doitNormaliserUneQuantiteAdministree(BigDecimal recue, String attendue) {
        // Act
        QuantiteAdministree quantite = new QuantiteAdministree(recue);

        // Assert
        assertThat(quantite.valeur().toPlainString()).isEqualTo(attendue);
    }

    @ParameterizedTest(name = "« {0} » refusée")
    @NullSource
    @ValueSource(strings = {"0", "-1", "10000000", "1.00001"})
    void doitRefuserUneQuantiteInvalideEnNommantLeChamp(BigDecimal recue) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new QuantiteAdministree(recue))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("quantite", QuantiteAdministree.INVALIDE));
    }

    static Stream<Arguments> originesInvalides() {
        String longue = "X".repeat(61);
        return Stream.of(Arguments.of(null, "EXE-1", "GESPHARX", "connecteur"), Arguments.of("X".repeat(41), "EXE-1", "GESPHARX",
                "connecteur"), Arguments.of("GX-HULL", longue, "GESPHARX", "identifiantSource"),
                Arguments.of("GX-HULL", "EXE\u00071", "GESPHARX", "identifiantSource"),
                Arguments.of("GX-HULL", " ", "GESPHARX", "identifiantSource"),
                Arguments.of("GX-HULL", "EXE-1", "X".repeat(31), "systemeSource"));
    }

    @ParameterizedTest(name = "{3} refusé")
    @MethodSource("originesInvalides")
    void doitRefuserUneOrigineInvalideEnNommantLeChamp(String connecteur, String identifiant, String systeme, String champ) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new OrigineAdministration(
                new OrigineAdministration.CleSource(connecteur, identifiant), systeme, "MSG-1"))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp(champ, OrigineAdministration.INVALIDE));
    }

    @ParameterizedTest(name = "contrôle « {0} » refusé")
    @NullSource
    @ValueSource(strings = {" "})
    void doitRefuserUnControleInvalide(String controle) {
        // Arrange
        OrigineAdministration.CleSource cle = new OrigineAdministration.CleSource("GX-HULL", "EXE-1");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new OrigineAdministration(cle, "GESPHARX", controle))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("controle", OrigineAdministration.INVALIDE));
    }

    @Test
    void doitExigerUneCleSource() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new OrigineAdministration(null, "GESPHARX", "MSG-1"))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("identifiantSource", OrigineAdministration.INVALIDE));
    }

    @Test
    void doitPorterLaMemeAdministrationParUnAutreMessage() {
        // Arrange
        OrigineAdministration origine = new OrigineAdministration(new OrigineAdministration.CleSource("GX-HULL", "EXE-1"),
                "GESPHARX", "MSG-1");

        // Act
        OrigineAdministration correction = origine.parLeMessage("MSG-2");

        // Assert
        assertThat(correction).isEqualTo(new OrigineAdministration(origine.cle(), "GESPHARX", "MSG-2"));
    }

    @ParameterizedTest(name = "{0} → {0}")
    @ValueSource(strings = {"AJOUT", "REMPLACEMENT", "ANNULATION"})
    void doitConvertirUneActionConnue(String nom) {
        // Act
        ActionAdministration action = ActionAdministration.depuis(nom);

        // Assert
        assertThat(action.name()).isEqualTo(nom);
    }

    @ParameterizedTest(name = "« {0} » refusée")
    @NullSource
    @ValueSource(strings = {"ajout", "SUPPRESSION"})
    void doitRefuserUneActionInconnueAUnCodeStable(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ActionAdministration.depuis(nom))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("action", ActionAdministration.INVALIDE));
    }

    @Test
    void doitAdmettreUnePrescriptionAbsenteOuBornee() {
        // Act
        Prescription prescription = new Prescription(Optional.of("Q8H"), Optional.of("X".repeat(60)), Optional.empty());

        // Assert
        assertThat(prescription.frequence()).contains("Q8H");
        assertThat(Prescription.AUCUNE.ordonnance()).isEmpty();
    }

    @ParameterizedTest(name = "prescripteur « {0} », « {1} » refusé")
    @CsvSource({"'',Tremblay", "1234567,''", "1234567,NOM-DE-121-CARACTERES-" + "TROP-LONG-POUR-UN-PRESCRIPTEUR-ADMIS-"
            + "PAR-LA-PHARMACIE-TROP-LONG-POUR-UN-PRESCRIPTEUR-ADMIS-PAR-LA-PHARMACIE-X"})
    void doitRefuserUnPrescripteurInvalide(String identifiant, String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Prescripteur(identifiant, Optional.of(nom)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("prescripteur", Prescripteur.INVALIDE));
    }

    @Test
    void doitAccepterUnPrescripteurSansNom() {
        // Act
        Prescripteur prescripteur = new Prescripteur("1234567", Optional.empty());

        // Assert
        assertThat(new Prescription(Optional.empty(), Optional.empty(), Optional.of(prescripteur)).prescripteur()).contains(prescripteur);
    }

    @ParameterizedTest(name = "{2} refusée")
    @CsvSource({"QUOTIDIEN-TROP-LONGUE-1,ORD,frequence", "Q8H,'',ordonnance"})
    void doitRefuserUnePrescriptionInvalideEnNommantLeChamp(String frequence, String ordonnance, String champ) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new Prescription(Optional.of(frequence), Optional.of(ordonnance), Optional.empty()))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp(champ, Prescription.INVALIDE));
    }

    @Test
    void doitBornerUnePeriodeOuverteAuxDatesAdmises() {
        // Act
        PeriodeJours periode = PeriodeJours.TOUTE;

        // Assert
        assertThat(periode.premierJour()).isEqualTo(LocalDate.parse("1800-01-01"));
        assertThat(periode.dernierJour()).isEqualTo(LocalDate.parse("2200-12-31"));
    }

    @ParameterizedTest(name = "du {0} au {1}")
    @CsvSource({"2026-11-01,2026-11-30,2026-11-01,2026-11-30", "2026-11-27,2026-11-27,2026-11-27,2026-11-27",
            "2026-11-01,,2026-11-01,2200-12-31", ",2026-11-30,1800-01-01,2026-11-30"})
    void doitAdmettreUnePeriodeDontLaFinNePrecedePasLeDebut(LocalDate du, LocalDate au, LocalDate premier, LocalDate dernier) {
        // Act
        PeriodeJours periode = new PeriodeJours(Optional.ofNullable(du), Optional.ofNullable(au));

        // Assert
        assertThat(periode.premierJour()).isEqualTo(premier);
        assertThat(periode.dernierJour()).isEqualTo(dernier);
    }

    @ParameterizedTest(name = "du {0} au {1} : {2} sur {3}")
    @CsvSource({"1799-12-31,,pharmacie.administration.date-invalide,du", "2201-01-01,,pharmacie.administration.date-invalide,du",
            ",1799-12-31,pharmacie.administration.date-invalide,au", ",2201-01-01,pharmacie.administration.date-invalide,au",
            "2026-11-30,2026-11-01,pharmacie.administration.periode-invalide,au"})
    void doitRefuserUnePeriodeInvalideEnNommantLeChamp(LocalDate du, LocalDate au, String code, String champ) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new PeriodeJours(Optional.ofNullable(du), Optional.ofNullable(au)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp(champ, code));
    }

    static Stream<Arguments> refus() {
        return Stream.of(Arguments.of((Supplier<RuntimeException>) AdministrationRefusee::medicamentSansCorrespondance,
                        "pharmacie.administration.medicament-sans-correspondance"),
                Arguments.of((Supplier<RuntimeException>) AdministrationRefusee::antimicrobienInconnu,
                        "pharmacie.administration.antimicrobien-inconnu"),
                Arguments.of((Supplier<RuntimeException>) AdministrationRefusee::voieSansCorrespondance,
                        "pharmacie.administration.voie-sans-correspondance"),
                Arguments.of((Supplier<RuntimeException>) AdministrationRefusee::uniteSansCorrespondance,
                        "pharmacie.administration.unite-sans-correspondance"),
                Arguments.of((Supplier<RuntimeException>) AdministrationRefusee::originaleInconnue,
                        "pharmacie.administration.originale-inconnue"),
                Arguments.of((Supplier<RuntimeException>) ReceptionConcurrente::new, "pharmacie.administration.reception-concurrente"),
                Arguments.of((Supplier<RuntimeException>) HistoriqueIncoherent::new, "pharmacie.administration.historique-incoherent"),
                Arguments.of((Supplier<RuntimeException>) AdministrationRefusee::dejaAnnulee, "pharmacie.administration.deja-annulee"),
                Arguments.of((Supplier<RuntimeException>) UsagerIntrouvable::new, "pharmacie.patient.introuvable"));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("refus")
    void doitPorterUnCodeStable(Supplier<RuntimeException> refus, String code) {
        // Act
        RuntimeException exception = refus.get();

        // Assert
        assertThat(exception).hasMessage(code);
    }
}
