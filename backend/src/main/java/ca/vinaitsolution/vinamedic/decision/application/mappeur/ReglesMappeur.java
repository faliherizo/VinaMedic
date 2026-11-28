package ca.vinaitsolution.vinamedic.decision.application.mappeur;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.VersionRegleVue;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;

/**
 * Règle lue → règle publiée par l'API : les sujets des rédacteurs et décideurs deviennent leurs noms affichés (ADR 0040 ; jamais
 * le sujet), et la version qui s'applique ce jour-là est signalée (approuvée, d'effet au plus tard ce jour, la plus récente, active).
 */
public final class ReglesMappeur {

    private static final String APPROUVEE = "APPROUVEE";

    private ReglesMappeur() {
    }

    public static RegleVue nommer(RegleVue regle, LocataireId locataire, AnnuaireAuteurs annuaire, LocalDate jour) {
        Optional<Integer> enVigueur = regle.versions().stream()
                .filter(version -> version.statut().equals(APPROUVEE) && !version.effetDu().isAfter(jour))
                .max(Comparator.comparing(VersionRegleVue::effetDu).thenComparingInt(VersionRegleVue::numero))
                .filter(VersionRegleVue::estActive).map(VersionRegleVue::numero);
        return new RegleVue(regle.id(), regle.code(), regle.libelles(), regle.version(), regle.versions().stream()
                .map(version -> version.avecNoms(nom(version.redigePar(), locataire, annuaire),
                        nom(version.decidePar(), locataire, annuaire), enVigueur.filter(numero -> numero == version.numero())
                                .isPresent())).toList());
    }

    private static Optional<String> nom(Optional<String> sujet, LocataireId locataire, AnnuaireAuteurs annuaire) {
        return sujet.flatMap(texte -> annuaire.nomAffiche(locataire, new Acteur(texte)));
    }
}
