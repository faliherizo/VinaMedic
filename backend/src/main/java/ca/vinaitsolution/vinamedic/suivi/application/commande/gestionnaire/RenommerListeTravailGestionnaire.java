package ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.application.commande.RenommerListeTravailCommande;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;

/** Renomme une liste visible de l'utilisateur, sur la version lue (409 nommant l'auteur, ADR 0040). */
public class RenommerListeTravailGestionnaire {

    private final PorteeListes portee;
    private final Horloge horloge;

    public RenommerListeTravailGestionnaire(PorteeListes portee, Horloge horloge) {
        this.portee = portee;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(RenommerListeTravailCommande commande) {
        ListeTravail liste = portee.visible(commande.locataire(), commande.liste());
        ListeTravail renommee = liste.renommer(commande.nom(), new Modification(commande.versionLue(), commande.auteur(),
                horloge.maintenant()));
        portee.listes().enregistrer(renommee, commande.versionLue());
        return renommee.revision().version();
    }
}
