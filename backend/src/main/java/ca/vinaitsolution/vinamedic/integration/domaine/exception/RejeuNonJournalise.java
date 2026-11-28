package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/**
 * Le journal de configuration a refusé l'entrée d'un rejeu (VM-04b, ADR 0013) : le rejeu est annulé avec son effet ; la trace et
 * le contenu conservé restent tels qu'avant. Motif exact plutôt qu'une erreur technique.
 */
public class RejeuNonJournalise extends RegleMetierViolee {

    public static final String CODE = "integration.message.rejeu-non-journalise";

    /** @param refus refus du journal, gardé comme cause pour le diagnostic (jamais rendu au client) */
    public RejeuNonJournalise(RuntimeException refus) {
        super(CODE);
        initCause(refus);
    }
}
