package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.suivi.application.critere.ChampTriListe;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Tri des usagers d'une liste (EF-17, CA-5) : priorité d'alerte (plus petit rang d'abord), âge, sexe, spécialité, motif, durée ;
 * ascendant ou descendant ; une valeur absente vient toujours en dernier ; l'identifiant de l'usager départage (pagination stable).
 */
public final class TriUsagersListe {

    private static final Map<ChampTriListe, Function<UsagerListeVue, Optional<? extends Comparable<?>>>> CLES = Map.of(
            ChampTriListe.PRIORITE, usager -> usager.alertes().prioriteRang(),
            ChampTriListe.AGE, usager -> clinique(usager).flatMap(UsagerListeVue.Clinique::age),
            ChampTriListe.SEXE, usager -> clinique(usager).flatMap(UsagerListeVue.Clinique::sexe),
            ChampTriListe.SPECIALITE, usager -> clinique(usager).flatMap(UsagerListeVue.Clinique::specialite)
                    .map(UsagerListeVue.CodeVue::code),
            ChampTriListe.MOTIF, usager -> clinique(usager).flatMap(UsagerListeVue.Clinique::motif).map(UsagerListeVue.CodeVue::code),
            ChampTriListe.DUREE, usager -> usager.sejour().map(sejour -> sejour.periode().dureeJours()));

    private TriUsagersListe() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Comparator<UsagerListeVue> comparateur(ChampTriListe champ, boolean estDescendant) {
        Comparator<Comparable> valeurs = estDescendant ? Comparator.<Comparable>reverseOrder() : Comparator.<Comparable>naturalOrder();
        Function<UsagerListeVue, Optional<? extends Comparable<?>>> cle = CLES.get(champ);
        Comparator<UsagerListeVue> principal = Comparator.comparing(usager -> (Comparable) cle.apply(usager).orElse(null),
                Comparator.nullsLast(valeurs));
        return principal.thenComparing(UsagerListeVue::patientId);
    }

    private static Optional<UsagerListeVue.Clinique> clinique(UsagerListeVue usager) {
        return usager.sejour().map(UsagerListeVue.SejourVue::clinique);
    }
}
