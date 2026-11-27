package ca.vinaitsolution.vinamedic.support;

import ca.vinaitsolution.vinamedic.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Set;

/** Doublure du registre des tenants : tenants actifs fixés, aucun administrateur initial. */
public record RegistreLocatairesFixe(Set<LocataireId> actifs) implements RegistreLocataires {

    @Override
    public boolean estActif(LocataireId locataire) {
        return actifs.contains(locataire);
    }

    @Override
    public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
        return false;
    }
}
