package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;

/** Fermeture d'un socket en fin de vie (arrêt, connexion terminée) : un échec n'a plus de conséquence et n'est que tracé. */
public final class Fermeture {

    private static final Logger JOURNAL = LoggerFactory.getLogger(Fermeture.class);

    private Fermeture() {
    }

    public static void silencieuse(Closeable ressource) {
        try {
            ressource.close();
        } catch (IOException ignoree) {
            JOURNAL.debug("Fermeture MLLP : {}", ignoree.getClass().getSimpleName());
        }
    }
}
