package ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.suivi.application.commande.CreerListeTravailCommande;
import ca.vinaitsolution.vinamedic.suivi.application.mappeur.ListesTravailMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListesTropNombreuses;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

/**
 * Crée une liste de travail (EF-09, CA-1) : l'unité d'une portée d'unité doit être une unité du tenant dans la portée de
 * l'utilisateur (sinon 400 sur {@code uniteId}, sans dire si elle existe ailleurs) ; au plus {@value ListeTravail#MAXIMUM_PAR_TENANT}
 * listes par tenant.
 */
public class CreerListeTravailGestionnaire {

    public static final String UNITE_INCONNUE = "suivi.liste-travail.unite-inconnue";

    private final PorteeListes portee;
    private final Horloge horloge;
    private final GenerateurIdentifiant identifiants;

    public CreerListeTravailGestionnaire(PorteeListes portee, Horloge horloge, GenerateurIdentifiant identifiants) {
        this.portee = portee;
        this.horloge = horloge;
        this.identifiants = identifiants;
    }

    public ListeTravailVue traiter(CreerListeTravailCommande commande) {
        commande.portee().unite().filter(unite -> portee.uniteAutorisee(commande.locataire(), unite).isEmpty()).ifPresent(unite -> {
            throw ValidationEchouee.surLeChamp("uniteId", UNITE_INCONNUE);
        });
        if (portee.listes().nombre(commande.locataire()) >= ListeTravail.MAXIMUM_PAR_TENANT) {
            throw new ListesTropNombreuses();
        }
        ListeTravail liste = ListeTravail.creer(new ListeTravail.Identite(new ListeTravailId(identifiants.nouveau()), commande.locataire()),
                commande.nom(), commande.portee(), new ActionDatee(commande.auteur(), horloge.maintenant()));
        portee.listes().ajouter(liste);
        return ListesTravailMappeur.liste(liste);
    }
}
