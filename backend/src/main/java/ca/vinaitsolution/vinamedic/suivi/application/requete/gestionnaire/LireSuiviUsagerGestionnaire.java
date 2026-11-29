package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireSuiviUsagerRequete;
import ca.vinaitsolution.vinamedic.suivi.application.vue.SuiviUsagerVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;

import java.util.Optional;

/**
 * Suivi d'un usager du tenant (EF-17) : vide si l'usager est inconnu ou d'un autre tenant (404) ; « aucun » s'il n'est pas suivi ;
 * sinon le nom affiché du responsable, s'il s'agit du lecteur, depuis quand et la version (ETag).
 */
public class LireSuiviUsagerGestionnaire {

    private final RepertoirePatients patients;
    private final SuiviUsagerRepository suivis;
    private final AnnuaireAuteurs annuaire;

    public LireSuiviUsagerGestionnaire(RepertoirePatients patients, SuiviUsagerRepository suivis, AnnuaireAuteurs annuaire) {
        this.patients = patients;
        this.suivis = suivis;
        this.annuaire = annuaire;
    }

    public Optional<SuiviUsagerVue> traiter(LireSuiviUsagerRequete requete) {
        if (!patients.existe(requete.locataire(), requete.usager().valeur().toString())) {
            return Optional.empty();
        }
        return Optional.of(suivis.parUsager(requete.locataire(), requete.usager())
                .map(suivi -> new SuiviUsagerVue(true, annuaire.nomAffiche(requete.locataire(), suivi.responsable()),
                        suivi.responsable().equals(requete.lecteur()), Optional.of(suivi.depuis()),
                        Optional.of(suivi.revision().version().numero())))
                .orElse(SuiviUsagerVue.AUCUN));
    }
}
