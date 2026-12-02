package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.CalculerAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LibellesAntibiogrammeGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.IsolatsOrganismeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeCumuleMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.ParametresCumulMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.VoisinsMicrobiologie;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.publication.adaptateur.ResistancesCumuleesAdaptateur;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.ECOLI;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Port publié des profils de résistance (VM-15) : les cases du calcul de VM-14, en types neutres, filtres compris. */
class ResistancesCumuleesAdaptateurTest {

    private static final LocalDate DU = LocalDate.parse("2026-01-01");
    private static final LocalDate AU = LocalDate.parse("2026-06-30");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final AntibiogrammesMemoire stockage = new AntibiogrammesMemoire();
    private final ParametresCumulMemoire parametres = new ParametresCumulMemoire();
    private final VoisinsMicrobiologie voisins = new VoisinsMicrobiologie(locataire);
    private final PresencesUnites parcours = (tenant, perimetre, periode, limite) -> new LotPresencesVue(List.of(), false);
    private final ResistancesCumulees port = new ResistancesCumuleesAdaptateur(new CalculerAntibiogrammeCumuleGestionnaire(parametres,
            parcours, new AntibiogrammeCumuleMemoire(stockage), new LibellesAntibiogrammeGestionnaire(voisins, voisins, voisins)));

    @BeforeEach
    void enregistrerLeJeuDeReferenceAuSeuilDeTrois() {
        JeuCumulReference.enregistrer(locataire, new LocataireId(UUID.randomUUID()), stockage::ajouter, stockage::ajouterVersion);
        voisins.valeurFixe(voisins.catalogueOrganismes(), ECOLI, "ECOLI", true);
        voisins.antimicrobien("CEFTRI", "CRO", "J01DD04");
        voisins.antimicrobien("MERO", "MEM", "J01DH02");
        voisins.antimicrobien("VANCO", "VAN", "J01XA01");
        ParametresCumul courants = parametres.charger(locataire);
        VersionAgregat lue = courants.revision().version();
        courants.redefinir(new ParametresCumul.Definition(new SeuilIsolats(3), Set.of()), new Modification(lue, new Acteur("alice"),
                Instant.parse("2026-11-20T15:00:00Z")));
        parametres.enregistrer(courants, lue);
    }

    @Test
    void doitRendreChaqueCaseEnComptesEtPourcentageSensible() {
        // Act
        List<ResistancePublieeVue> profils = port.calculer(locataire, DU, AU, new ResistancesCumulees.Filtres(Set.of(), Set.of()));

        // Assert
        assertThat(profils).extracting(ResistancePublieeVue::antimicrobien, ResistancePublieeVue::comptes,
                        ResistancePublieeVue::pourcentageSensible)
                .containsExactlyInAnyOrder(tuple("CEFTRI", new ResistancePublieeVue.Comptes(3, 1, 1), Optional.of(new BigDecimal("60.00"))),
                        tuple("MERO", new ResistancePublieeVue.Comptes(3, 0, 0), Optional.of(new BigDecimal("100.00"))),
                        tuple("VANCO", new ResistancePublieeVue.Comptes(1, 0, 0), Optional.empty()));
        assertThat(profils).filteredOn(profil -> profil.antimicrobien().equals("CEFTRI")).singleElement()
                .satisfies(profil -> assertThat(profil.libellesAntimicrobien()).isNotEmpty());
    }

    @Test
    void doitRetenirLesOrganismesEtAntimicrobiensDemandes() {
        // Act
        List<ResistancePublieeVue> profils = port.calculer(locataire, DU, AU, new ResistancesCumulees.Filtres(Set.of(ECOLI.toString()),
                Set.of("MERO")));

        // Assert
        assertThat(profils).extracting(ResistancePublieeVue::antimicrobien).containsExactly("MERO");
    }

    @Test
    void doitCompterLesPremiersIsolatsDesOrganismesDemandes() {
        // Act
        List<IsolatsOrganismeVue> isolats = port.isolats(locataire, DU, AU, new ResistancesCumulees.Filtres(Set.of(ECOLI.toString()),
                Set.of("MERO")));

        // Assert
        assertThat(isolats).singleElement().satisfies(organisme -> {
            assertThat(organisme.organisme()).isEqualTo(ECOLI.toString());
            assertThat(organisme.isolats()).isEqualTo(5);
        });
    }

    @Test
    void doitRestreindreLeCalculAuPerimetreDemande() {
        // Arrange
        ResistancesCumulees.Perimetre installation = new ResistancesCumulees.Perimetre(Set.of(UUID.randomUUID().toString()), Set.of());

        // Act
        List<ResistancePublieeVue> profils = port.calculer(locataire, DU, AU, new ResistancesCumulees.Filtres(Set.of(), Set.of(),
                installation));

        // Assert
        assertThat(profils).isEmpty();
    }

    @Test
    void doitRefuserUneUniteIllisibleSurSonChamp() {
        // Arrange
        ResistancesCumulees.Filtres filtres = new ResistancesCumulees.Filtres(Set.of(), Set.of(),
                new ResistancesCumulees.Perimetre(Set.of(), Set.of("pas-une-unite")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> port.isolats(locataire, DU, AU, filtres))
                .satisfies(erreur -> assertThat(erreur.erreurs().getFirst().champ()).isEqualTo("unites"));
    }

    @Test
    void doitRefuserUnOrganismeIllisibleSurSonChamp() {
        // Arrange
        ResistancesCumulees.Filtres filtres = new ResistancesCumulees.Filtres(Set.of("pas-un-uuid"), Set.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> port.calculer(locataire, DU, AU, filtres))
                .satisfies(erreur -> assertThat(erreur.erreurs().getFirst().code()).isEqualTo("microbiologie.cumul.organisme-invalide"));
    }
}
