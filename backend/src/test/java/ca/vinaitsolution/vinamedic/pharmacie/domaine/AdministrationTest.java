package ca.vinaitsolution.vinamedic.pharmacie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AdministrationRefusee;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Historique des administrations (VM-04, ADR 0042) : une correction est une nouvelle ligne qui clôt, jamais une réécriture. */
class AdministrationTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(locataire, "PIP-TAZO");
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final Administration ajout = AdministrationFabrique.ajout(AdministrationFabrique.faits(patient, antimicrobien,
            LocalDateTime.parse("2026-11-27T23:45")), locataire, "EXE-77-1");

    @Test
    void doitRecevoirUnAjoutQuiNeClotRien() {
        // Act
        Administration recue = Administration.recue(new Administration.Identite(ajout.id(), locataire), ajout.origine(),
                ajout.faits(), AdministrationFabrique.RECUE_LE);

        // Assert
        assertThat(recue).isEqualTo(ajout);
        assertThat(recue.action()).isEqualTo(ActionAdministration.AJOUT);
        assertThat(recue.cloture()).isEmpty();
    }

    @Test
    void doitDaterLAdministrationAuJourDeLInstantAdministre() {
        // Act
        LocalDate jour = ajout.jour();

        // Assert
        assertThat(jour).isEqualTo(LocalDate.parse("2026-11-27"));
    }

    @Test
    void doitRemplacerParUneNouvelleLigneQuiClotLAncienne() {
        // Arrange
        AdministrationId nouvelle = new AdministrationId(UUID.randomUUID());
        Administration.Faits corriges = new Administration.Faits(patient, Optional.empty(),
                AdministrationFabrique.dose(antimicrobien, "2.25"), LocalDateTime.parse("2026-11-28T00:15"),
                ajout.faits().prescription());

        // Act
        Administration remplacement = ajout.remplaceePar(nouvelle, "MSG-U", corriges, AdministrationFabrique.RECUE_LE);

        // Assert
        assertThat(remplacement.id()).isEqualTo(nouvelle);
        assertThat(remplacement.action()).isEqualTo(ActionAdministration.REMPLACEMENT);
        assertThat(remplacement.cloture()).contains(ajout.id());
        assertThat(remplacement.origine()).isEqualTo(new OrigineAdministration(AdministrationFabrique.cle("EXE-77-1"), AdministrationFabrique.SYSTEME, "MSG-U"));
        assertThat(remplacement.faits()).isEqualTo(corriges);
        assertThat(remplacement.jour()).isEqualTo(LocalDate.parse("2026-11-28"));
    }

    @Test
    void doitAnnulerParUneNouvelleLigneQuiRecopieLesValeurs() {
        // Act
        Administration annulation = ajout.annuleePar(new AdministrationId(UUID.randomUUID()), "MSG-D", AdministrationFabrique.RECUE_LE);

        // Assert
        assertThat(annulation.action()).isEqualTo(ActionAdministration.ANNULATION);
        assertThat(annulation.cloture()).contains(ajout.id());
        assertThat(annulation.faits()).isEqualTo(ajout.faits());
        assertThat(annulation.origine().controle()).isEqualTo("MSG-D");
    }

    @Test
    void doitRefuserDeCorrigerUneAnnulation() {
        // Arrange
        Administration annulation = ajout.annuleePar(new AdministrationId(UUID.randomUUID()), "MSG-D", AdministrationFabrique.RECUE_LE);
        AdministrationId autre = new AdministrationId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> annulation.annuleePar(autre, "MSG-D2", AdministrationFabrique.RECUE_LE))
                .isInstanceOf(AdministrationRefusee.class).hasMessage(AdministrationRefusee.ORIGINALE);
    }

    @Test
    void doitRefuserDeRemplacerUneAnnulation() {
        // Arrange
        Administration annulation = ajout.annuleePar(new AdministrationId(UUID.randomUUID()), "MSG-D", AdministrationFabrique.RECUE_LE);
        AdministrationId autre = new AdministrationId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> annulation.remplaceePar(autre, "MSG-U", ajout.faits(), AdministrationFabrique.RECUE_LE))
                .isInstanceOf(AdministrationRefusee.class);
    }

    @Test
    void doitRefuserUnAjoutQuiCloturerait() {
        // Arrange
        Optional<AdministrationId> cloture = Optional.of(ajout.id());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Administration(new AdministrationId(UUID.randomUUID()),
                locataire, ajout.origine(), ActionAdministration.AJOUT, cloture, ajout.faits(), AdministrationFabrique.RECUE_LE));
    }

    @Test
    void doitRefuserUneCorrectionQuiNeClotRien() {
        // Arrange
        Optional<AdministrationId> aucune = Optional.empty();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Administration(new AdministrationId(UUID.randomUUID()),
                locataire, ajout.origine(), ActionAdministration.ANNULATION, aucune, ajout.faits(), AdministrationFabrique.RECUE_LE));
    }

    @Test
    void doitPublierUnEvenementEnTypesNeutres() {
        // Act
        AdministrationEnregistree evenement = ajout.evenement();

        // Assert
        assertThat(evenement).isEqualTo(new AdministrationEnregistree(locataire, ajout.id().valeur(), patient.valeur(),
                ajout.faits().sejour().map(sejour -> sejour.valeur()), "PIP-TAZO", "IV", LocalDate.parse("2026-11-27"), "AJOUT"));
    }

    @Test
    void doitPublierUnEvenementSansSejourQuandIlEstInconnu() {
        // Arrange
        Administration sansSejour = AdministrationFabrique.ajout(new Administration.Faits(patient, Optional.empty(),
                ajout.faits().dose(), ajout.faits().administreeLe(), ajout.faits().prescription()), locataire, "EXE-2");

        // Act
        AdministrationEnregistree evenement = sansSejour.evenement();

        // Assert
        assertThat(evenement.sejour()).isEmpty();
    }
}
