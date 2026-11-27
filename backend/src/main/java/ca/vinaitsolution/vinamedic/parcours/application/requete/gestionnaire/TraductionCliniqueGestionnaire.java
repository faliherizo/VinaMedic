package ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Traduction à la lecture (ST-16 a, ADR 0027) : spécialité et raison d'admission sont résolues par la correspondance en vigueur du
 * catalogue désigné ({@code parcours.specialite}, {@code parcours.raison-admission}), une fois par code distinct ; sans catalogue
 * désigné ou sans correspondance, le code reste non traduit. Une correspondance ajoutée plus tard s'applique à tout l'historique.
 */
public class TraductionCliniqueGestionnaire {

    public static final String ROLE_SPECIALITE = "parcours.specialite";
    public static final String ROLE_RAISON = "parcours.raison-admission";

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public TraductionCliniqueGestionnaire(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    /** Autant de séjours qu'en entrée : bornée par la lecture qui les fournit. */
    @ReferentielBorne
    public List<SejourVue> traduire(LocataireId locataire, List<SejourVue> sejours) {
        UnaryOperator<CliniqueVue> traducteur = traducteur(locataire);
        return sejours.stream().map(sejour -> sejour.avecClinique(traducteur.apply(sejour.clinique()))).toList();
    }

    /** Traducteur d'un contexte clinique pour une lecture : désignations lues une fois, chaque code distinct résolu une fois. */
    @ReferentielBorne
    public UnaryOperator<CliniqueVue> traducteur(LocataireId locataire) {
        Traducteur specialites = new Traducteur(locataire, designations.designe(locataire, ROLE_SPECIALITE));
        Traducteur raisons = new Traducteur(locataire, designations.designe(locataire, ROLE_RAISON));
        return clinique -> new CliniqueVue(clinique.medecinTraitant(), clinique.specialite().map(specialites::traduire),
                clinique.raisonAdmission().map(raisons::traduire), clinique.diagnostic());
    }

    /** Traducteur des spécialités pour une lecture (ventilation, ST-16 b) : chaque code distinct résolu une fois. */
    @ReferentielBorne
    public UnaryOperator<CliniqueVue.CodeVue> specialites(LocataireId locataire) {
        return new Traducteur(locataire, designations.designe(locataire, ROLE_SPECIALITE))::traduire;
    }

    /** Traduction d'un rôle, mémorisée par (système, code) le temps d'une lecture. */
    private final class Traducteur {

        private final LocataireId locataire;
        private final Optional<UUID> catalogue;
        private final Map<String, Map<String, String>> connus = new HashMap<>();

        private Traducteur(LocataireId locataire, Optional<UUID> catalogue) {
            this.locataire = locataire;
            this.catalogue = catalogue;
        }

        private CliniqueVue.CodeVue traduire(CliniqueVue.CodeVue code) {
            return code.avecLibelles(connus.computeIfAbsent(code.systeme() + "|" + code.code(), cle -> catalogue
                    .flatMap(designe -> catalogues.resoudre(locataire, designe.toString(), code.systeme(), code.code()))
                    .map(ValeurCatalogueVue::libelles).orElse(Map.of())));
        }
    }
}
