package ca.vinaitsolution.vinamedic.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.configuration.application.mappeur.ComplementAideVueMappeur;
import ca.vinaitsolution.vinamedic.configuration.application.requete.LireComplementAideRequete;
import ca.vinaitsolution.vinamedic.configuration.application.vue.ComplementAideVue;
import ca.vinaitsolution.vinamedic.configuration.domaine.port.ComplementAideRepository;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.CleEcran;

import java.util.Optional;

/** Complément d'aide d'un écran pour toute session du tenant (MT-11, règle 8) ; aucun : vide (l'aide de l'éditeur suffit). */
public class LireComplementAideGestionnaire {

    private final ComplementAideRepository complements;

    public LireComplementAideGestionnaire(ComplementAideRepository complements) {
        this.complements = complements;
    }

    public Optional<ComplementAideVue> traiter(LireComplementAideRequete requete) {
        return complements.charger(requete.locataire(), new CleEcran(requete.cle())).map(ComplementAideVueMappeur::vue);
    }
}
