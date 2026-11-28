package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des paramètres de l'antibiogramme cumulé (VM-14), contre la doublure et contre l'adaptateur JPA (LSP, erreurs comprises). */
public interface ParametresCumulContrat {

    Instant LE = Instant.parse("2026-11-20T15:00:00Z");
    UUID ECOUVILLON = UUID.fromString("0e000000-0000-4000-8000-0000000000f9");

    ParametresCumulRepository parametres();

    private ParametresCumul definir(LocataireId locataire, int seuil, String auteur) {
        ParametresCumul courants = parametres().charger(locataire);
        VersionAgregat lue = courants.revision().version();
        courants.redefinir(new ParametresCumul.Definition(new SeuilIsolats(seuil), Set.of(ECOUVILLON)),
                new Modification(lue, new Acteur(auteur), LE));
        parametres().enregistrer(courants, lue);
        return courants;
    }

    @Test
    default void doitRendreLeSeuilDeLaNormeTantQueRienNEstEnregistre() {
        // Act
        ParametresCumul lus = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus.definition()).isEqualTo(ParametresCumul.Definition.PAR_DEFAUT);
        assertThat(lus.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    default void doitRelireLaDerniereVersionAvecSonAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        definir(locataire, 10, "alice");
        definir(locataire, 3, "bruno");

        // Act
        ParametresCumul lus = parametres().charger(locataire);

        // Assert
        assertThat(lus.definition().seuil()).isEqualTo(new SeuilIsolats(3));
        assertThat(lus.definition().specimensDepistage()).containsExactly(ECOUVILLON);
        assertThat(lus.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(lus.revision().auteur()).contains(new Acteur("bruno"));
        assertThat(lus.revision().le().truncatedTo(ChronoUnit.MILLIS)).isEqualTo(LE);
    }

    @Test
    default void doitRefuserUneVersionDejaPriseEnNommantSonAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresCumul perimes = parametres().charger(locataire);
        definir(locataire, 10, "alice");
        perimes.redefinir(new ParametresCumul.Definition(new SeuilIsolats(5), Set.of()),
                new Modification(VersionAgregat.INITIALE, new Acteur("bruno"), LE));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres().enregistrer(perimes, VersionAgregat.INITIALE))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).isEqualTo(Optional.of("alice")));
    }

    @Test
    default void doitCloisonnerLesParametresParTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        definir(locataire, 7, "alice");

        // Act
        ParametresCumul autre = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(autre.definition().seuil()).isEqualTo(SeuilIsolats.DEFAUT);
    }
}
