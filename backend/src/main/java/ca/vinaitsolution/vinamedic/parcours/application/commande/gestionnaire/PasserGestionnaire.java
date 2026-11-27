package ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.parcours.application.commande.PasserCommande;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PassageVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.evenement.MouvementEnregistre;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourIntrouvable;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;

import java.util.UUID;

/** Transfert (A02) ou sortie (A03) d'un séjour existant de l'installation ; un transfert est publié (ST-05). */
public class PasserGestionnaire {

    private final SejourRepository sejours;
    private final PublicateurEvenements publicateur;

    public PasserGestionnaire(SejourRepository sejours, PublicateurEvenements publicateur) {
        this.sejours = sejours;
        this.publicateur = publicateur;
    }

    public void traiter(PasserCommande commande) {
        PassageVue passage = commande.passage();
        Sejour sejour = sejours.parNumero(commande.locataire(), new InstallationRef(UUID.fromString(passage.installationId())),
                new NumeroVisite(passage.numeroVisite())).orElseThrow(SejourIntrouvable::new);
        passage.uniteId().ifPresentOrElse(
                unite -> sejour.transferer(new UniteRef(UUID.fromString(unite)), passage.moment()),
                () -> sejour.sortir(passage.moment()));
        sejours.mettreAJour(sejour);
        if (passage.uniteId().isPresent()) {
            publicateur.publier(new MouvementEnregistre(commande.locataire(), new MouvementEnregistre.Sujet(
                    sejour.contexte().patient().valeur(), sejour.id().valeur(), sejour.contexte().installation().valeur()),
                    NatureMouvement.TRANSFERT.name(), passage.moment()));
        }
    }
}
