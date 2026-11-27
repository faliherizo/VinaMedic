package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinamedic.identite.application.commande.ControlerDebitCommande;
import ca.vinaitsolution.vinamedic.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CleDebit;

/**
 * Limite de débit des routes anonymes de la connexion locale (API4:2023, ASVS V2.2.1) : par origine réseau, puis par organisation
 * visée. Le refus (429) ne dépend que du nombre de demandes, jamais de l'existence d'un compte ou d'une organisation.
 */
public class ControlerDebitGestionnaire {

    public static final String CODE = "identite.connexion.debit-depasse";

    private final LimiteDebit limite;

    public ControlerDebitGestionnaire(LimiteDebit limite) {
        this.limite = limite;
    }

    public void traiter(ControlerDebitCommande commande) {
        exiger(new CleDebit(CleDebit.Portee.ORIGINE, commande.origine()));
        exiger(new CleDebit(CleDebit.Portee.ORGANISATION, commande.organisation().valeur()));
    }

    private void exiger(CleDebit cle) {
        limite.consommer(cle).ifPresent(attente -> {
            throw new DebitDepasse(CODE, attente);
        });
    }
}
