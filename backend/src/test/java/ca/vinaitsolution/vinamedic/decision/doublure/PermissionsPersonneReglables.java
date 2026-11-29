package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.decision.application.port.PermissionsPersonne;

import java.util.Set;

/** Doublure de {@code PermissionsPersonne} : la personne porte d'abord la permission de traiter les alertes, puis la perd. */
public final class PermissionsPersonneReglables implements PermissionsPersonne {

    private Set<String> permissions = Set.of(TRAITER_ALERTES);

    public void retirer() {
        permissions = Set.of();
    }

    @Override
    public Set<String> permissions() {
        return permissions;
    }
}
