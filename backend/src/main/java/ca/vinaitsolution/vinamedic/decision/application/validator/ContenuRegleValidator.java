package ca.vinaitsolution.vinamedic.decision.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.RedigerVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.PrioritesNonDesignees;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeParametre;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * Contenu d'une version de règle (EF-23) : chaque erreur nomme son champ, toutes sont rapportées en une fois — stratégie livrée,
 * paramètres de la stratégie (forme, bornes, cohérence), molécules connues du référentiel (VM-01), priorité de l'échelle du
 * tenant, suggestion bilingue, date d'effet, délai de réarmement.
 */
public class ContenuRegleValidator {

    public static final String REQUIS = "commun.validation.requis";
    public static final String MOLECULE_INCONNUE = "decision.parametre.molecule-inconnue";
    public static final String PRIORITE_INCONNUE = "decision.regle.priorite-inconnue";

    private final PolitiquesDepistage politiques;
    private final ReferentielAntimicrobiens referentiel;
    private final EchellePriorites echelle;

    public ContenuRegleValidator(PolitiquesDepistage politiques, ReferentielAntimicrobiens referentiel, EchellePriorites echelle) {
        this.politiques = politiques;
        this.referentiel = referentiel;
        this.echelle = echelle;
    }

    /**
     * @throws PrioritesNonDesignees si le tenant n'a pas désigné son échelle de priorité
     * @throws ValidationEchouee portant toutes les erreurs
     */
    public ContenuRegle valider(LocataireId locataire, RedigerVersionCommande.Contenu saisi, ErreursValidation erreurs) {
        if (!echelle.estDesignee(locataire)) {
            throw new PrioritesNonDesignees();
        }
        Optional<TypeCritere> strategie = erreurs.champ(() -> strategie(saisi.strategie()));
        Optional<Parametres> parametres = erreurs.champ(() -> new Parametres(Optional.ofNullable(saisi.parametres())
                .orElse(Map.of())));
        strategie.ifPresent(type -> parametres.ifPresent(valeurs -> verifierParametres(locataire, type, valeurs, erreurs)));
        verifierPriorite(locataire, saisi.priorite(), erreurs);
        Optional<TexteBilingue> suggestion = erreurs.champ(() -> TexteBilingue.lire("suggestion", ContenuRegle.SUGGESTION_MAXIMALE,
                saisi.suggestion()));
        if (saisi.effetDu() == null) {
            erreurs.ajouter("effetDu", REQUIS);
        }
        if (saisi.delaiRearmementJours() == null) {
            erreurs.ajouter("delaiRearmementJours", REQUIS);
        } else {
            erreurs.champ(() -> {
                ContenuRegle.verifierDelai(saisi.delaiRearmementJours());
                return saisi.delaiRearmementJours();
            });
        }
        erreurs.verifier();
        return new ContenuRegle(strategie.orElseThrow(), parametres.orElseThrow(), saisi.priorite(), saisi.effetDu(),
                suggestion.orElseThrow(), saisi.delaiRearmementJours(), !Boolean.FALSE.equals(saisi.estActive()));
    }

    private static TypeCritere strategie(String code) {
        return Arrays.stream(TypeCritere.values()).filter(type -> type.name().equals(code)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("strategie", PolitiquesDepistage.STRATEGIE_NON_LIVREE));
    }

    private void verifierParametres(LocataireId locataire, TypeCritere type, Parametres valeurs, ErreursValidation erreurs) {
        Optional<Parametres> valides = erreurs.champ(() -> {
            politiques.valider(type, valeurs);
            return valeurs;
        });
        valides.ifPresent(parametres -> politiques.parametres(type).stream()
                .filter(definition -> definition.type() == TypeParametre.MOLECULES)
                .filter(definition -> parametres.codes(definition.nom()).stream()
                        .anyMatch(code -> referentiel.parCode(locataire, code).isEmpty()))
                .map(DefinitionParametre::champ).forEach(champ -> erreurs.ajouter(champ, MOLECULE_INCONNUE)));
    }

    private void verifierPriorite(LocataireId locataire, String priorite, ErreursValidation erreurs) {
        Optional<String> forme = erreurs.champ(() -> {
            ContenuRegle.verifierPriorite(priorite);
            return priorite;
        });
        forme.filter(code -> echelle.priorites(locataire).stream().map(PrioriteVue::code).noneMatch(code::equals))
                .ifPresent(code -> erreurs.ajouter("priorite", PRIORITE_INCONNUE));
    }
}
