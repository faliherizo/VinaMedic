package ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteIdentiteExterne;
import ca.vinaitsolution.vinamedic.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.AuthentificationCourante;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.DecodeurFournisseurs;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Identité externe posée dans le jeton par {@link DecodeurFournisseurs} ; un jeton d'une autre origine n'en porte jamais. */
@Component
public class ContexteIdentiteExterneJetonAdaptateur implements ContexteIdentiteExterne {

    @Override
    public Optional<IdentiteExterneVue> identite() {
        Jwt jeton = AuthentificationCourante.jeton();
        return Optional.ofNullable(jeton.getClaimAsString(RevendicationsJeton.SUJET_EXTERNE))
                .map(sujet -> new IdentiteExterneVue(jeton.getClaimAsString(RevendicationsJeton.EMETTEUR), sujet));
    }

    @Override
    public boolean estRattachee() {
        return !AuthentificationCourante.jeton().getSubject().startsWith(RevendicationsJeton.PREFIXE_NON_RATTACHE);
    }
}
