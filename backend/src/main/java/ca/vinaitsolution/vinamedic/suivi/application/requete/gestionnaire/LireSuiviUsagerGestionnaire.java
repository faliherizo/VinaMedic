package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireSuiviUsagerRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers;
import ca.vinaitsolution.vinamedic.suivi.application.vue.SuiviUsagerVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;

import java.util.Optional;

/**
 * Suivi d'un usager du tenant (EF-17) : vide si l'usager est inconnu, d'un autre tenant ou hors de la portée d'installation (404) ; « aucun » s'il n'est pas suivi ;
 * sinon le nom affiché du responsable, s'il s'agit du lecteur, depuis quand et la version (ETag).
 */
public class LireSuiviUsagerGestionnaire {

    private final PorteeUsagers usagers;
    private final SuiviUsagerRepository suivis;
    private final AnnuaireAuteurs annuaire;

    public LireSuiviUsagerGestionnaire(PorteeUsagers usagers, SuiviUsagerRepository suivis, AnnuaireAuteurs annuaire) {
        this.usagers = usagers;
        this.suivis = suivis;
        this.annuaire = annuaire;
    }

    public Optional<SuiviUsagerVue> traiter(LireSuiviUsagerRequete requete) {
        if (!usagers.estVisible(requete.locataire(), requete.usager(), PorteeListes.GERER, PorteeListes.TRANSFERER)) {
            return Optional.empty();
        }
        return Optional.of(suivis.parUsager(requete.locataire(), requete.usager())
                .map(suivi -> new SuiviUsagerVue(true, annuaire.nomAffiche(requete.locataire(), suivi.responsable()),
                        suivi.responsable().equals(requete.lecteur()), Optional.of(suivi.depuis()),
                        Optional.of(suivi.revision().version().numero())))
                .orElse(SuiviUsagerVue.AUCUN));
    }
}
