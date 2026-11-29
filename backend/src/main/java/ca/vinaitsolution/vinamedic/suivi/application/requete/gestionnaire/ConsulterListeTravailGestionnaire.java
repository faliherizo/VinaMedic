package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ConsulterListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionUsagersListe;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.ResponsablesSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;

import java.util.List;

/**
 * Usagers d'une liste visible (séquence S2, EF-09, EF-17) : composés à la lecture (ADR 0053), triés, puis paginés ; le responsable
 * du suivi n'est lu que pour la page rendue.
 */
public class ConsulterListeTravailGestionnaire {

    private final PorteeListes portee;
    private final CompositionUsagersListe composition;
    private final ResponsablesSuivi responsables;

    public ConsulterListeTravailGestionnaire(PorteeListes portee, CompositionUsagersListe composition,
                                             ResponsablesSuivi responsables) {
        this.portee = portee;
        this.composition = composition;
        this.responsables = responsables;
    }

    public Page<UsagerListeVue> traiter(ConsulterListeTravailRequete requete) {
        ListeTravail liste = portee.visible(requete.locataire(), requete.liste());
        List<UsagerListeVue> usagers = composition.composer(requete.locataire(), liste, requete.criteres());
        Pagination pagination = requete.pagination();
        int debut = Math.min(pagination.decalage(), usagers.size());
        List<UsagerListeVue> page = usagers.subList(debut, Math.min(debut + pagination.taille(), usagers.size()));
        return new Page<>(responsables.completer(requete.locataire(), page), pagination.page(), pagination.taille(), usagers.size());
    }
}
