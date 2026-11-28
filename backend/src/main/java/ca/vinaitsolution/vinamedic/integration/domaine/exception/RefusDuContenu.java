package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/**
 * Refus que seule la source peut corriger, en renvoyant un message rectifié (VM-04b) : aucune configuration du tenant ne le
 * lèverait, donc le message n'est pas proposé au rejeu depuis l'écran et son contenu n'est pas conservé (minimisation). Un renvoi
 * du même MSH-10 retraite la trace en exception (09_integrations_hl7.md §2, ENF-14).
 */
public abstract class RefusDuContenu extends RegleMetierViolee {

    protected RefusDuContenu(String code) {
        super(code);
    }
}
