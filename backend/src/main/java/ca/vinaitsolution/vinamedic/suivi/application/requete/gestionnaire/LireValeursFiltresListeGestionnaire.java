package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.suivi.application.critere.CriteresListeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireValeursFiltresListeRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionUsagersListe;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ValeursFiltresListeVue;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Valeurs des filtres d'une liste visible (VM-26) : la liste est composée sans filtre, comme sa page (ADR 0053, même portée
 * d'installation), et seules les valeurs portées par ses usagers sont proposées ; un usager sans séjour n'en apporte aucune.
 */
public class LireValeursFiltresListeGestionnaire {

    private final PorteeListes portee;
    private final CompositionUsagersListe composition;

    public LireValeursFiltresListeGestionnaire(PorteeListes portee, CompositionUsagersListe composition) {
        this.portee = portee;
        this.composition = composition;
    }

    @LectureComposeeBornee(borne = "membres de la liste ≤ " + CompositionUsagersListe.BORNE
            + " (ListeTropVolumineuse au-delà) ; au plus autant de valeurs par filtre")
    public ValeursFiltresListeVue traiter(LireValeursFiltresListeRequete requete) {
        List<UsagerListeVue.Clinique> cliniques = composition.composer(requete.locataire(), portee.visible(requete.locataire(),
                requete.liste()), CriteresListeTravail.PAR_DEFAUT).stream().flatMap(usager -> usager.sejour().stream())
                .map(UsagerListeVue.SejourVue::clinique).toList();
        return new ValeursFiltresListeVue(distincts(cliniques, UsagerListeVue.Clinique::medecin, UsagerListeVue.MedecinVue::code),
                distincts(cliniques, UsagerListeVue.Clinique::motif, UsagerListeVue.CodeVue::code),
                distincts(cliniques, UsagerListeVue.Clinique::specialite, UsagerListeVue.CodeVue::code));
    }

    private static <T> List<T> distincts(List<UsagerListeVue.Clinique> cliniques, Function<UsagerListeVue.Clinique, Optional<T>> valeur,
                                         Function<T, String> code) {
        Map<String, T> parCode = new TreeMap<>(Comparator.naturalOrder());
        cliniques.forEach(clinique -> valeur.apply(clinique).ifPresent(trouvee -> parCode.putIfAbsent(code.apply(trouvee), trouvee)));
        return List.copyOf(parCode.values());
    }
}
