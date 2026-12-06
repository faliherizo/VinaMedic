package ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.parcours.application.commande.AnnulerCommande;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AnnulationVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourIntrouvable;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;

import java.util.UUID;

/** Annulation d'une admission (A11, VM-20 : le séjour entier), d'un transfert (A12) ou d'une sortie (A13) : le mouvement reste dans l'historique, marqué annulé (ST-04, CA-3). */
public class AnnulerGestionnaire {

    private final SejourRepository sejours;

    public AnnulerGestionnaire(SejourRepository sejours) {
        this.sejours = sejours;
    }

    public void traiter(AnnulerCommande commande) {
        AnnulationVue annulation = commande.annulation();
        Sejour sejour = sejours.parNumero(commande.locataire(), new InstallationRef(UUID.fromString(annulation.installationId())),
                new NumeroVisite(annulation.numeroVisite())).orElseThrow(SejourIntrouvable::new);
        sejour.annuler(NatureMouvement.valueOf(annulation.nature()), annulation.moment());
        sejours.mettreAJour(sejour);
    }
}
