package ca.vinaitsolution.vinamedic.suivi.application.mappeur;

import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.LigneTempsVue;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Libellés de la ligne du temps (EF-02) : une valeur de catalogue retirée du tenant garde son identifiant sans libellé ; un
 * antimicrobien absent du référentiel garde son code.
 */
public final class LibellesMappeur {

    private LibellesMappeur() {
    }

    public static LigneTempsVue.LibelleVue valeur(UUID id, Map<UUID, ValeurCatalogueVue> valeurs) {
        return Optional.ofNullable(valeurs.get(id))
                .map(valeur -> new LigneTempsVue.LibelleVue(Optional.of(id), Optional.of(valeur.code()), Optional.empty(),
                        valeur.libelles()))
                .orElseGet(() -> new LigneTempsVue.LibelleVue(Optional.of(id), Optional.empty(), Optional.empty(), Map.of()));
    }

    public static LigneTempsVue.LibelleVue antimicrobien(String code, Map<String, AntimicrobienPublieVue> antimicrobiens) {
        return Optional.ofNullable(antimicrobiens.get(code))
                .map(trouve -> new LigneTempsVue.LibelleVue(Optional.empty(), Optional.of(code),
                        Optional.ofNullable(trouve.abreviation()), trouve.libelles()))
                .orElseGet(() -> new LigneTempsVue.LibelleVue(Optional.empty(), Optional.of(code), Optional.empty(), Map.of()));
    }
}
