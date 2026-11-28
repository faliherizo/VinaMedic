package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/**
 * Version de règle lue. {@code redigePar} et {@code decidePar} : sujets tels que lus en base, remplacés par les noms affichés
 * ({@code avecNoms}) avant de quitter l'application ; vides si aucun compte ne porte ce sujet. {@code estEnVigueur} : la version
 * qui s'applique aujourd'hui.
 */
public record VersionRegleVue(int numero, String strategie, Map<String, String> parametres, String priorite, LocalDate effetDu,
                              Map<String, String> suggestion, int delaiRearmementJours, boolean estActive, String statut,
                              Optional<String> redigePar, Instant redigeLe, Optional<String> decidePar,
                              Optional<Instant> decideLe, Optional<String> motifRefus, boolean estEnVigueur) {

    public VersionRegleVue {
        parametres = Map.copyOf(parametres);
        suggestion = Map.copyOf(suggestion);
    }

    public VersionRegleVue avecNoms(Optional<String> redacteur, Optional<String> decideur, boolean enVigueur) {
        return new VersionRegleVue(numero, strategie, parametres, priorite, effetDu, suggestion, delaiRearmementJours, estActive,
                statut, redacteur, redigeLe, decideur, decideLe, motifRefus, enVigueur);
    }
}
