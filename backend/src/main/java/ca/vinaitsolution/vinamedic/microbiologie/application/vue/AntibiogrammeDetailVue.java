package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Antibiogramme d'un usager et libellés résolus à la lecture (EF-02 : l'abréviation en vigueur s'affiche sans redéploiement) :
 * organismes du catalogue du laboratoire, antimicrobiens du référentiel ; une valeur absente n'a pas de libellé.
 */
public record AntibiogrammeDetailVue(AntibiogrammeVue antibiogramme, Map<UUID, ValeurCatalogueVue> organismes,
                                     Map<String, AntimicrobienPublieVue> antimicrobiens) {

    public AntibiogrammeDetailVue {
        Objects.requireNonNull(antibiogramme, "antibiogramme");
        organismes = Map.copyOf(organismes);
        antimicrobiens = Map.copyOf(antimicrobiens);
    }
}
