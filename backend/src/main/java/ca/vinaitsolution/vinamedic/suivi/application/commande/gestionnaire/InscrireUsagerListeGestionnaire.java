package ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.suivi.application.commande.InscrireUsagerListeCommande;
import ca.vinaitsolution.vinamedic.suivi.application.mappeur.ListesTravailMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers;
import ca.vinaitsolution.vinamedic.suivi.application.vue.EntreeListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;

import java.time.Instant;
import java.util.Optional;

/**
 * Inscrit un usager dans une liste visible (EF-09, CA-2, CA-3) : usager du tenant et dans la portée d'installation de l'utilisateur
 * (sinon 404). Un usager déjà retiré est réinscrit sur la version courante de son entrée (écriture conditionnelle) ; un usager déjà
 * inscrit est un conflit (409) ; au plus {@value EntreeListe#MAXIMUM_PAR_LISTE} entrées par liste, borne tenue par le dépôt sous
 * verrou de la liste.
 */
public class InscrireUsagerListeGestionnaire {

    private final PorteeListes portee;
    private final EntreeListeRepository entrees;
    private final PorteeUsagers usagers;
    private final Horloge horloge;

    public InscrireUsagerListeGestionnaire(PorteeListes portee, EntreeListeRepository entrees, PorteeUsagers usagers, Horloge horloge) {
        this.portee = portee;
        this.entrees = entrees;
        this.usagers = usagers;
        this.horloge = horloge;
    }

    public EntreeListeVue traiter(InscrireUsagerListeCommande commande) {
        portee.visible(commande.locataire(), commande.liste());
        usagers.exigerVisible(commande.locataire(), commande.usager(), PorteeListes.GERER);
        EntreeListe.Cle cle = new EntreeListe.Cle(commande.locataire(), commande.liste(), commande.usager());
        Instant maintenant = horloge.maintenant();
        Optional<EntreeListe> existante = entrees.parCle(cle);
        if (existante.isPresent()) {
            EntreeListe courante = existante.get();
            EntreeListe reinscrite = courante.reinscrire(commande.saisie().annotation(),
                    new Modification(courante.revision().version(), commande.auteur(), maintenant));
            entrees.enregistrer(reinscrite, courante.revision().version());
            return ListesTravailMappeur.entree(reinscrite);
        }
        EntreeListe entree = EntreeListe.inscrire(cle, commande.saisie(), new ActionDatee(commande.auteur(), maintenant));
        entrees.ajouter(entree);
        return ListesTravailMappeur.entree(entree);
    }
}
