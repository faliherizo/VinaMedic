package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

class SessionsLocalesFixesTest implements SessionsLocalesContrat {

    private final SessionsLocalesFixes sessions = new SessionsLocalesFixes();

    @Override
    public SessionsLocales sessions() {
        return sessions;
    }

    @Override
    public void preparer(LocataireId locataire, Compte compte) {
        sessions.preparer(locataire, compte);
    }
}
