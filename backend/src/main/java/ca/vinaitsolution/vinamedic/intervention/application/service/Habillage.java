package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.vue.EntreeInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Habille les interventions lues pour la réponse : libellés courants des types et résultats (catalogues désignés ; un code
 * inconnu du catalogue garde son code seul) et nom affiché des auteurs (« une autre personne » au client si aucun compte ; le
 * sujet n'est jamais rendu). Chaque nom est résolu une fois par lecture.
 */
public class Habillage {

    private final CataloguesIntervention catalogues;
    private final AnnuaireAuteurs annuaire;

    public Habillage(CataloguesIntervention catalogues, AnnuaireAuteurs annuaire) {
        this.catalogues = catalogues;
        this.annuaire = annuaire;
    }

    /** Ce qu'il faut pour habiller une lecture : valeurs des deux catalogues, noms déjà résolus. */
    public Contexte contexte(LocataireId locataire) {
        return new Contexte(locataire, parCode(catalogues.types(locataire)), parCode(catalogues.resultats(locataire)), new HashMap<>());
    }

    private static Map<String, ValeurInterventionVue> parCode(List<ValeurInterventionVue> valeurs) {
        return valeurs.stream().collect(Collectors.toMap(ValeurInterventionVue::code, Function.identity(), (premiere, autre) -> premiere));
    }

    public InterventionResumeVue resume(Contexte contexte, InterventionResumeVue lue) {
        InterventionResumeVue.Etat etat = lue.etat();
        return lue.habiller(new InterventionResumeVue.Etat(contexte.type(etat.type().code()),
                etat.resultat().map(valeur -> contexte.resultat(valeur.code())), etat.recommandation()),
                nom(contexte, lue.consignation().par()));
    }

    public InterventionVue detail(Contexte contexte, InterventionVue lue) {
        return new InterventionVue(resume(contexte, lue.resume()), lue.historique().stream().map(entree -> entree(contexte, entree))
                .toList());
    }

    private EntreeInterventionVue entree(Contexte contexte, EntreeInterventionVue lue) {
        return lue.habiller(lue.type().map(valeur -> contexte.type(valeur.code())),
                lue.resultat().map(valeur -> contexte.resultat(valeur.code())), nom(contexte, lue.par()));
    }

    /** Nom affiché ; vide (chaîne vide) si aucun compte ne porte ce sujet : le client écrit alors « une autre personne ». */
    private String nom(Contexte contexte, String sujet) {
        return contexte.noms().computeIfAbsent(sujet, inconnu -> annuaire.nomAffiche(contexte.locataire(), new Acteur(inconnu))
                .orElse(""));
    }

    /** Valeurs des catalogues par code et noms déjà résolus, le temps d'une lecture. */
    public record Contexte(LocataireId locataire, Map<String, ValeurInterventionVue> types, Map<String, ValeurInterventionVue> resultats,
                           Map<String, String> noms) {

        ValeurInterventionVue type(String code) {
            return Optional.ofNullable(types.get(code)).orElseGet(() -> ValeurInterventionVue.inconnue(code));
        }

        ValeurInterventionVue resultat(String code) {
            return Optional.ofNullable(resultats.get(code)).orElseGet(() -> ValeurInterventionVue.inconnue(code));
        }
    }
}
