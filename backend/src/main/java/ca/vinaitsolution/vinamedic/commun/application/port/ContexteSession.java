package ca.vinaitsolution.vinamedic.commun.application.port;

import java.time.Instant;
import java.util.Optional;

/** Session de la requête en cours : instant de l'authentification qui l'a ouverte, s'il est connu (ASVS V3.3.2). */
public interface ContexteSession {

    Optional<Instant> authentifieLe();
}
