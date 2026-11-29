package ca.vinaitsolution.vinamedic.decision.infrastructure.session.adaptateur;

import ca.vinaitsolution.vinamedic.decision.application.port.PermissionsPersonne;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Autorités posées par la chaîne de sécurité après résolution côté serveur (MT-07) ; hors requête authentifiée, aucune
 * permission (refus par défaut).
 */
public class PermissionsPersonneAdaptateur implements PermissionsPersonne {

    @Override
    public Set<String> permissions() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication()).map(Authentication::getAuthorities)
                .stream().flatMap(autorites -> autorites.stream().map(GrantedAuthority::getAuthority))
                .collect(Collectors.toUnmodifiableSet());
    }
}
