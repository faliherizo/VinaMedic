package ca.vinaitsolution.vinamedic.notification.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.incident.domaine.evenement.EvenementSecuriteSignale;
import ca.vinaitsolution.vinamedic.notification.application.commande.PreparerNotificationsCommande;
import ca.vinaitsolution.vinamedic.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.domaine.valeur.TypeNotification;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Signalement immédiat d'un événement de sécurité (ST-12 a, règle 3) : notifications préparées dans la transaction de la détection. */
@Component
public class EvenementSecuriteSignaleEcouteur {

    private final PreparerNotificationsGestionnaire preparation;

    public EvenementSecuriteSignaleEcouteur(PreparerNotificationsGestionnaire preparation) {
        this.preparation = preparation;
    }

    @EventListener
    public void preparer(EvenementSecuriteSignale evenement) {
        preparation.traiter(new PreparerNotificationsCommande(evenement.locataire(), TypeNotification.EVENEMENT_SECURITE.name()));
    }
}
