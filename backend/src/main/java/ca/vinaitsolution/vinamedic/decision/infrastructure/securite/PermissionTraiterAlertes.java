package ca.vinaitsolution.vinamedic.decision.infrastructure.securite;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * La personne de la requête en cours porte-t-elle {@code decision.alertes.traiter} (permissions résolues côté serveur, ADR 0007) ?
 * Lue par le port publié {@code TraitementAlertes} : le module qui possède l'alerte décide seul qui peut la clore (VM-12).
 */
public class PermissionTraiterAlertes implements BooleanSupplier {

    @Override
    public boolean getAsBoolean() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication()).map(Authentication::getAuthorities)
                .stream().flatMap(autorites -> autorites.stream().map(GrantedAuthority::getAuthority))
                .anyMatch(ReglesAccesDecision.TRAITER_ALERTES::equals);
    }
}
