package ca.vinaitsolution.vinamedic.rapport.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.IsolatsOrganismeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Port publié des résistances simulé pour les sources de rapport : réponses choisies par l'essai, appels retenus. */
public final class ResistancesFixes implements ResistancesCumulees {

    /** Un appel reçu : période, filtres, et s'il demandait les isolats. */
    public record Appel(LocalDate du, LocalDate au, Filtres filtres, boolean estIsolats) {
    }

    private final Function<Filtres, List<ResistancePublieeVue>> profils;
    private final Function<Filtres, List<IsolatsOrganismeVue>> isolats;
    private final List<Appel> appels = new ArrayList<>();

    public ResistancesFixes(Function<Filtres, List<ResistancePublieeVue>> profils, Function<Filtres, List<IsolatsOrganismeVue>> isolats) {
        this.profils = profils;
        this.isolats = isolats;
    }

    @Override
    public List<ResistancePublieeVue> calculer(LocataireId locataire, LocalDate du, LocalDate au, Filtres filtres) {
        appels.add(new Appel(du, au, filtres, false));
        return profils.apply(filtres);
    }

    @Override
    public List<IsolatsOrganismeVue> isolats(LocataireId locataire, LocalDate du, LocalDate au, Filtres filtres) {
        appels.add(new Appel(du, au, filtres, true));
        return isolats.apply(filtres);
    }

    public List<Appel> appels() {
        return List.copyOf(appels);
    }
}
