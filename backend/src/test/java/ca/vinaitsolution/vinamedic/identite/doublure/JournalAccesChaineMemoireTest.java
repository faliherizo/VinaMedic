package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;

/** La doublure du journal des accès chaîné respecte le contrat de ses ports (LSP). */
class JournalAccesChaineMemoireTest implements JournalAccesChaineContrat {

    private final JournalAccesChaineMemoire memoire = new JournalAccesChaineMemoire(texte -> Integer.toHexString(texte.hashCode()));

    @Override
    public JournalAcces journal() {
        return memoire;
    }

    @Override
    public ChaineJournalAccesLecture chaine() {
        return memoire;
    }
}
