package ca.vinaitsolution.vinamedic.microbiologie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Paramètres de l'antibiogramme cumulé (VM-14, R-3, R-8) : défaut de la norme, nouvelle version sur la version lue seulement. */
class ParametresCumulTest {

    private static final Instant LE = Instant.parse("2026-11-20T15:00:00Z");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Test
    void doitPartirDuSeuilDeLaNormeSansSpecimenExclu() {
        // Act
        ParametresCumul initiaux = ParametresCumul.initiaux(locataire);

        // Assert
        assertThat(initiaux.locataire()).isEqualTo(locataire);
        assertThat(initiaux.definition().seuil()).isEqualTo(SeuilIsolats.DEFAUT);
        assertThat(initiaux.definition().specimensDepistage()).isEmpty();
        assertThat(initiaux.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(initiaux.revision().auteur()).isEmpty();
    }

    @Test
    void doitRedefinirSurLaVersionLueEtEnNommerLAuteur() {
        // Arrange
        ParametresCumul parametres = ParametresCumul.initiaux(locataire);
        UUID ecouvillon = UUID.randomUUID();

        // Act
        parametres.redefinir(new ParametresCumul.Definition(new SeuilIsolats(10), Set.of(ecouvillon)),
                new Modification(VersionAgregat.INITIALE, new Acteur("alice"), LE));

        // Assert
        assertThat(parametres.definition().seuil()).isEqualTo(new SeuilIsolats(10));
        assertThat(parametres.definition().specimensDepistage()).containsExactly(ecouvillon);
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(parametres.revision().auteur()).contains(new Acteur("alice"));
    }

    @Test
    void doitRefuserUneDefinitionPrepareeSurUneVersionDepassee() {
        // Arrange
        ParametresCumul parametres = ParametresCumul.initiaux(locataire);
        parametres.redefinir(ParametresCumul.Definition.PAR_DEFAUT, new Modification(VersionAgregat.INITIALE, new Acteur("alice"),
                LE));
        Modification perimee = new Modification(VersionAgregat.INITIALE, new Acteur("bruno"), LE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres.redefinir(ParametresCumul.Definition.PAR_DEFAUT, perimee))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).isEqualTo(Optional.of("alice")));
    }

    @Test
    void doitRefuserPlusDeCinquanteSpecimensDeDepistage() {
        // Arrange
        Set<UUID> specimens = Stream.generate(UUID::randomUUID).limit(51).collect(Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ParametresCumul.Definition(SeuilIsolats.DEFAUT,
                specimens)).satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("specimensDepistage",
                ParametresCumul.TROP_DE_SPECIMENS)));
    }

    @Test
    void doitFigerLesSpecimensDeLaDefinition() {
        // Arrange
        Set<UUID> specimens = new LinkedHashSet<>(Set.of(UUID.randomUUID()));

        // Act
        ParametresCumul.Definition definition = new ParametresCumul.Definition(SeuilIsolats.DEFAUT, specimens);

        // Assert
        assertThat(definition.specimensDepistage()).isUnmodifiable().isEqualTo(specimens);
    }
}
