package ca.vinaitsolution.vinamedic.microbiologie.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LibellesAntibiogrammeGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.ListerAntibiogrammesRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.ListerAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeDetailVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.AntibiogrammeId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.VoisinsMicrobiologie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique.PRELEVEMENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lecture des antibiogrammes d'un usager et libellés en vigueur (VM-05, CA-7 ; EF-02). */
class ListerAntibiogrammesTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID patient = UUID.randomUUID();
    private final AntibiogrammesMemoire memoire = new AntibiogrammesMemoire();
    private final VoisinsMicrobiologie voisins = new VoisinsMicrobiologie(locataire);
    private final ListerAntibiogrammesGestionnaire liste = new ListerAntibiogrammesGestionnaire(memoire, voisins,
            new LibellesAntibiogrammeGestionnaire(voisins, voisins, voisins));
    private UUID sarm;

    @BeforeEach
    void configurer() {
        sarm = voisins.valeur(voisins.catalogueOrganismes(), "SARM", "MRSA");
        voisins.antimicrobien("PIP-TAZO", "PTZ-L");
        voisins.patient(patient);
    }

    @Test
    void doitJoindreLesLibellesEnVigueurDeLOrganismeEtDeLAntimicrobien() {
        // Arrange
        memoire.ajouter(antibiogramme("PIP-TAZO"));

        // Act
        Page<AntibiogrammeDetailVue> page = lire(liste);

        // Assert
        assertThat(page.elements()).singleElement().satisfies(detail -> {
            assertThat(detail.organismes().get(sarm).code()).isEqualTo("SARM");
            assertThat(detail.antimicrobiens().get("PIP-TAZO").abreviation()).isEqualTo("PTZ-L");
        });
    }

    @Test
    void doitLaisserSansLibelleUnAntimicrobienRetireDuReferentiel() {
        // Arrange
        memoire.ajouter(antibiogramme("RETIRE"));

        // Act
        Page<AntibiogrammeDetailVue> page = lire(liste);

        // Assert
        assertThat(page.elements().getFirst().antimicrobiens()).isEmpty();
    }

    @Test
    void doitLaisserSansLibelleDOrganismeQuandLeCatalogueNEstPlusDesigne() {
        // Arrange
        memoire.ajouter(antibiogramme("PIP-TAZO"));
        ListerAntibiogrammesGestionnaire sansCatalogue = new ListerAntibiogrammesGestionnaire(memoire, voisins,
                new LibellesAntibiogrammeGestionnaire(new VoisinsMicrobiologie(locataire), voisins, voisins));

        // Act
        Page<AntibiogrammeDetailVue> page = lire(sansCatalogue);

        // Assert
        assertThat(page.elements().getFirst().organismes()).isEmpty();
    }

    @Test
    void doitRendreUnePageVideSansLibelle() {
        // Act
        Page<AntibiogrammeDetailVue> page = lire(liste);

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isZero();
    }

    @Test
    void doitTenirPourIntrouvableUnUsagerInconnuDuTenant() {
        // Arrange
        ListerAntibiogrammesRequete requete = new ListerAntibiogrammesRequete(locataire, UUID.randomUUID(), new Pagination(1, 20));

        // Act & Assert
        assertThatExceptionOfType(PatientInconnu.class).isThrownBy(() -> liste.traiter(requete))
                .extracting(PatientInconnu::code).isEqualTo(PatientInconnu.CODE);
    }

    private Page<AntibiogrammeDetailVue> lire(ListerAntibiogrammesGestionnaire gestionnaire) {
        return gestionnaire.traiter(new ListerAntibiogrammesRequete(locataire, patient, new Pagination(1, 20)));
    }

    private Antibiogramme antibiogramme(String antimicrobien) {
        Sensibilite ligne = new Sensibilite(new CodeAntimicrobien(antimicrobien), Interpretation.S, Optional.empty(),
                Optional.empty(), Optional.empty());
        return Antibiogramme.recevoir(new AntibiogrammeId(UUID.randomUUID()), locataire, new Antibiogramme.Rattachement(
                        new PatientRef(patient), new ResultatRef(UUID.randomUUID()), new OrigineAntibiogramme("SIL-P", "L-1"),
                        new NumeroIsolat("1"), AntibiogrammeFabrique.INSTALLATION),
                AntibiogrammeFabrique.reception(StatutAntibiogramme.FINAL, new VersionAntibiogramme.Constats(sarm,
                        AntibiogrammeFabrique.SPECIMEN, Optional.empty(), PRELEVEMENT, List.of(ligne))));
    }
}
