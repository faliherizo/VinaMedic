package ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinamedic.commun.application.vue.PersonneHabiliteeVue;
import ca.vinaitsolution.vinamedic.suivi.application.commande.PrendreEnChargeSuiviCommande;
import ca.vinaitsolution.vinamedic.suivi.application.service.EcritureSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.DestinataireNonHabilite;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;

import java.util.Optional;

/**
 * Prend en charge le suivi d'un usager du tenant, dans la portée d'installation de l'utilisateur (sinon 404) (EF-17, CA-7) : pour l'auteur, ou pour une personne habilitée
 * ({@value PorteeListes#GERER}, compte actif ; sinon 422). Écriture et journalisation dans la même unité de travail ; un usager déjà
 * suivi est un conflit (409).
 */
public class PrendreEnChargeSuiviGestionnaire {

    private final PorteeUsagers usagers;
    private final PersonnesHabilitees personnes;
    private final EcritureSuivi ecriture;
    private final Horloge horloge;

    public PrendreEnChargeSuiviGestionnaire(PorteeUsagers usagers, PersonnesHabilitees personnes, EcritureSuivi ecriture,
                                            Horloge horloge) {
        this.usagers = usagers;
        this.personnes = personnes;
        this.ecriture = ecriture;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(PrendreEnChargeSuiviCommande commande) {
        usagers.exigerVisible(commande.locataire(), commande.usager(), PorteeListes.TRANSFERER);
        Acteur responsable = commande.destinataire().map(destinataire -> personnes.parId(commande.locataire(), destinataire,
                        PorteeListes.GERER).map(PersonneHabiliteeVue::sujet)
                .filter(sujet -> usagers.estVisiblePour(commande.locataire(), commande.usager(), sujet, PorteeListes.GERER)).map(Acteur::new).orElseThrow(DestinataireNonHabilite::new))
                .orElse(commande.auteur());
        SuiviUsager.Changement changement = SuiviUsager.prendreEnCharge(commande.locataire(), commande.usager(), responsable,
                new ActionDatee(commande.auteur(), horloge.maintenant()));
        return ecriture.appliquer(changement, Optional.empty());
    }
}
