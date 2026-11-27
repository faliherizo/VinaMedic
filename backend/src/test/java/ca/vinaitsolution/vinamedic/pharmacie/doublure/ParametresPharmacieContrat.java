package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des paramètres de la pharmacie, exécuté contre la doublure et contre Spring Data JPA (LSP) : version 0 sans auteur
 * avant toute désignation, +1 par désignation sur la version lue, refus nommant l'auteur sur une version dépassée (ADR 0040).
 */
public interface ParametresPharmacieContrat {

    ParametresPharmacieRepository parametres();

    private static ParametresPharmacie.Designation designation() {
        return new ParametresPharmacie.Designation(Optional.of(new CatalogueRef(UUID.randomUUID())),
                Optional.of(new CatalogueRef(UUID.randomUUID())));
    }

    /** Désigne sur les paramètres lus, comme le gestionnaire, et rend la version lue. */
    private VersionAgregat designer(ParametresPharmacie lus, ParametresPharmacie.Designation nouvelle) {
        VersionAgregat versionLue = lus.revision().version();
        lus.designer(nouvelle, new Modification(versionLue, AntimicrobienFabrique.AUTRE_AUTEUR, AntimicrobienFabrique.MODIFIE_LE));
        return versionLue;
    }

    @Test
    default void doitRendreDesParametresVidesALaVersionInitialeAvantTouteDesignation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresPharmacie lus = parametres().charger(locataire);

        // Assert
        assertThat(lus.designation()).isEqualTo(ParametresPharmacie.Designation.AUCUNE);
        assertThat(lus.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(lus.revision().auteur()).isEmpty();
    }

    @Test
    default void doitRelireLaDesignationEtSaRevisionDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresPharmacie lus = parametres().charger(locataire);
        VersionAgregat versionLue = designer(lus, designation());

        // Act
        parametres().enregistrer(lus, versionLue);

        // Assert
        ParametresPharmacie relus = parametres().charger(locataire);
        assertThat(relus.designation()).isEqualTo(lus.designation());
        assertThat(relus.revision()).isEqualTo(new Revision(new VersionAgregat(1), Optional.of(AntimicrobienFabrique.AUTRE_AUTEUR),
                AntimicrobienFabrique.MODIFIE_LE));
        assertThat(parametres().charger(new LocataireId(UUID.randomUUID())).designation())
                .isEqualTo(ParametresPharmacie.Designation.AUCUNE);
    }

    @Test
    default void doitRemplacerUneDesignationEtEnRetirerUne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresPharmacie premiers = parametres().charger(locataire);
        parametres().enregistrer(premiers, designer(premiers, designation()));
        ParametresPharmacie relus = parametres().charger(locataire);
        ParametresPharmacie.Designation partielle = new ParametresPharmacie.Designation(premiers.designation().voies(),
                Optional.empty());
        VersionAgregat versionLue = designer(relus, partielle);

        // Act
        parametres().enregistrer(relus, versionLue);

        // Assert
        ParametresPharmacie apres = parametres().charger(locataire);
        assertThat(apres.designation()).isEqualTo(partielle);
        assertThat(apres.revision().version()).isEqualTo(new VersionAgregat(2));
    }

    @Test
    default void doitRefuserUneDesignationSurUneVersionDepasseeEnNommantLAuteurCourant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresPharmacie premiers = parametres().charger(locataire);
        ParametresPharmacie seconds = parametres().charger(locataire);
        parametres().enregistrer(premiers, designer(premiers, designation()));
        VersionAgregat depassee = designer(seconds, designation());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres().enregistrer(seconds, depassee))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains(AntimicrobienFabrique.AUTRE_AUTEUR.sujet()));
    }
}
