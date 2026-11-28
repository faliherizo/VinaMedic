package ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.AntimicrobienInconnu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.ParametresIncomplets;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ObservationSource;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.UUID;

/**
 * Traduit les codes du système source en données du tenant (VM-05, CA-2) par les correspondances en vigueur : l'organisme dans le
 * catalogue des organismes du laboratoire, l'antibiotique dans le catalogue que le tenant désigne pour le rôle
 * {@value #ROLE_ANTIBIOTIQUES}, dont la valeur porte le code de l'antimicrobien du référentiel (VM-01). Aucun code n'a de valeur par
 * défaut.
 */
public class TraductionAntibiogrammeGestionnaire {

    public static final String ROLE_ANTIBIOTIQUES = "microbiologie.antibiotiques";

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;
    private final ReferentielAntimicrobiens antimicrobiens;
    private final CataloguesLaboratoire laboratoire;

    public TraductionAntibiogrammeGestionnaire(DesignationsCatalogues designations, ValeursCatalogue catalogues,
                                               ReferentielAntimicrobiens antimicrobiens, CataloguesLaboratoire laboratoire) {
        this.designations = designations;
        this.catalogues = catalogues;
        this.antimicrobiens = antimicrobiens;
        this.laboratoire = laboratoire;
    }

    /** Traducteur des codes d'un système source pour ce tenant ; catalogues désignés exigés. */
    public Traducteur preparer(LocataireId locataire, String systemeSource) {
        String organismes = laboratoire.catalogueOrganismes(locataire).orElseThrow(ParametresIncomplets::new);
        String antibiotiques = designations.designe(locataire, ROLE_ANTIBIOTIQUES).map(UUID::toString)
                .orElseThrow(ParametresIncomplets::new);
        return new Traducteur(locataire, systemeSource, organismes, antibiotiques);
    }

    /** Traduction des codes d'un système source dans les catalogues désignés du tenant. */
    public final class Traducteur {

        private final LocataireId locataire;
        private final String systemeSource;
        private final String organismes;
        private final String antibiotiques;

        private Traducteur(LocataireId locataire, String systemeSource, String organismes, String antibiotiques) {
            this.locataire = locataire;
            this.systemeSource = systemeSource;
            this.organismes = organismes;
            this.antibiotiques = antibiotiques;
        }

        /** Valeur du catalogue des organismes pour ce code source. */
        public UUID organisme(String codeSource) {
            return catalogues.resoudre(locataire, organismes, systemeSource, codeSource).map(ValeurCatalogueVue::id)
                    .orElseThrow(CorrespondanceAbsente::organisme);
        }

        /** Ligne de sensibilité : antimicrobien du référentiel, interprétation, valeur, unité et méthode lisibles. */
        public Sensibilite sensibilite(ObservationSource observation) {
            ValeurCatalogueVue valeur = catalogues.resoudre(locataire, antibiotiques, systemeSource, observation.code())
                    .orElseThrow(CorrespondanceAbsente::antibiotique);
            String code = antimicrobiens.parCode(locataire, valeur.code()).orElseThrow(AntimicrobienInconnu::new).code();
            return new Sensibilite(new CodeAntimicrobien(code), Interpretation.lire(observation.interpretation()),
                    ValeurMesuree.lire(observation.valeur()), Sensibilite.unite(observation.unite()),
                    Sensibilite.methode(observation.methode()));
        }
    }
}
