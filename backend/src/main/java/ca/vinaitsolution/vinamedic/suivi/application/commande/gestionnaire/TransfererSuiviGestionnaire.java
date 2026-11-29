package ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinamedic.commun.application.vue.PersonneHabiliteeVue;
import ca.vinaitsolution.vinamedic.suivi.application.commande.TransfererSuiviCommande;
import ca.vinaitsolution.vinamedic.suivi.application.service.EcritureSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.DestinataireNonHabilite;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviIntrouvable;

import java.util.Optional;

/**
 * Transfère le suivi d'un usager à une autre personne habilitée (EF-17, CA-7) sur la version lue : 404 si personne ne le suit,
 * 422 si le destinataire n'est pas habilité ou suit déjà l'usager, 409 nommant l'auteur si la version a changé. Journalisé dans la
 * transaction (domaine {@code suivi.suivi.transferer}).
 */
public class TransfererSuiviGestionnaire {

    private final PersonnesHabilitees personnes;
    private final EcritureSuivi ecriture;
    private final Horloge horloge;

    public TransfererSuiviGestionnaire(PersonnesHabilitees personnes, EcritureSuivi ecriture, Horloge horloge) {
        this.personnes = personnes;
        this.ecriture = ecriture;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(TransfererSuiviCommande commande) {
        SuiviUsager suivi = ecriture.suivis().parUsager(commande.locataire(), commande.usager()).orElseThrow(SuiviIntrouvable::new);
        Acteur destinataire = personnes.parId(commande.locataire(), commande.destinataire(), PorteeListes.GERER)
                .map(PersonneHabiliteeVue::sujet).map(Acteur::new).orElseThrow(DestinataireNonHabilite::new);
        SuiviUsager.Changement changement = suivi.transferer(destinataire, new Modification(commande.versionLue(), commande.auteur(),
                horloge.maintenant()));
        return ecriture.appliquer(changement, Optional.of(commande.versionLue()));
    }
}
