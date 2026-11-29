package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.vue.AuteurVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.EntreeInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Habille les interventions lues pour la réponse : libellés courants des types et résultats (catalogues désignés ; un code
 * inconnu du catalogue garde son code seul) et nom affiché des auteurs (vide si aucun compte ; le sujet n'est jamais rendu).
 * Chaque sujet distinct d'une lecture est résolu une seule fois, avant l'habillage.
 */
public class Habillage {

    private final CataloguesIntervention catalogues;
    private final AnnuaireAuteurs annuaire;

    public Habillage(CataloguesIntervention catalogues, AnnuaireAuteurs annuaire) {
        this.catalogues = catalogues;
        this.annuaire = annuaire;
    }

    public Page<InterventionResumeVue> page(LocataireId locataire, Page<InterventionResumeVue> lue) {
        Contexte contexte = contexte(locataire, lue.elements().stream().map(resume -> resume.consignation().par()));
        return lue.convertir(resume -> resume(contexte, resume));
    }

    public InterventionVue detail(LocataireId locataire, InterventionVue lue) {
        Contexte contexte = contexte(locataire, Stream.concat(Stream.of(lue.resume().consignation().par()),
                lue.historique().stream().map(EntreeInterventionVue::par)));
        return new InterventionVue(resume(contexte, lue.resume()), lue.historique().stream().map(entree -> entree(contexte, entree))
                .toList());
    }

    private Contexte contexte(LocataireId locataire, Stream<AuteurVue> auteurs) {
        Map<String, Optional<String>> noms = auteurs.map(AuteurVue::sujet).distinct()
                .collect(Collectors.toMap(Function.identity(), sujet -> annuaire.nomAffiche(locataire, new Acteur(sujet))));
        return new Contexte(parCode(catalogues.types(locataire)), parCode(catalogues.resultats(locataire)), noms);
    }

    private static Map<String, ValeurInterventionVue> parCode(List<ValeurInterventionVue> valeurs) {
        return valeurs.stream().collect(Collectors.toMap(ValeurInterventionVue::code, Function.identity(), (premiere, autre) -> premiere));
    }

    private static InterventionResumeVue resume(Contexte contexte, InterventionResumeVue lue) {
        InterventionResumeVue.Etat etat = lue.etat();
        return lue.habiller(new InterventionResumeVue.Etat(contexte.type(etat.type().code()),
                etat.resultat().map(valeur -> contexte.resultat(valeur.code())), etat.recommandation()),
                contexte.nommer(lue.consignation().par()));
    }

    private static EntreeInterventionVue entree(Contexte contexte, EntreeInterventionVue lue) {
        return lue.habiller(lue.type().map(valeur -> contexte.type(valeur.code())),
                lue.resultat().map(valeur -> contexte.resultat(valeur.code())), contexte.nommer(lue.par()));
    }

    /** Valeurs des catalogues par code et noms résolus par sujet, figés le temps d'une lecture. */
    private record Contexte(Map<String, ValeurInterventionVue> types, Map<String, ValeurInterventionVue> resultats,
                            Map<String, Optional<String>> noms) {

        Contexte {
            types = Map.copyOf(types);
            resultats = Map.copyOf(resultats);
            noms = Map.copyOf(noms);
        }

        ValeurInterventionVue type(String code) {
            return Optional.ofNullable(types.get(code)).orElseGet(() -> ValeurInterventionVue.inconnue(code));
        }

        ValeurInterventionVue resultat(String code) {
            return Optional.ofNullable(resultats.get(code)).orElseGet(() -> ValeurInterventionVue.inconnue(code));
        }

        AuteurVue nommer(AuteurVue auteur) {
            return auteur.nomme(noms.getOrDefault(auteur.sujet(), Optional.empty()));
        }
    }
}
