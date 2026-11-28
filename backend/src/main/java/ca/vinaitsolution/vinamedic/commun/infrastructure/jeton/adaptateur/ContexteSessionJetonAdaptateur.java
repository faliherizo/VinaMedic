package ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.AuthentificationCourante;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/** Instant d'authentification lu dans la revendication {@code auth_time} du jeton vérifié (secondes, ou instant déjà converti). */
@Component
public class ContexteSessionJetonAdaptateur implements ContexteSession {

    @Override
    public Optional<Instant> authentifieLe() {
        Object valeur = AuthentificationCourante.jeton().getClaims().get(RevendicationsJeton.AUTHENTIFIE_LE);
        if (valeur instanceof Instant instant) {
            return Optional.of(instant);
        }
        return valeur instanceof Number secondes ? Optional.of(Instant.ofEpochSecond(secondes.longValue())) : Optional.empty();
    }
}
