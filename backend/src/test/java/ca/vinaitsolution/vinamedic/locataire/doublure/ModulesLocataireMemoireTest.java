package ca.vinaitsolution.vinamedic.locataire.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinamedic.locataire.domaine.port.ModulesLocataireRepository;

import java.util.UUID;

/** Contrat des modules désactivés contre la doublure. */
class ModulesLocataireMemoireTest implements ModulesLocataireContrat {

    private final ModulesLocataireMemoire memoire = new ModulesLocataireMemoire();

    @Override
    public ModulesLocataireRepository modules() {
        return memoire;
    }

    @Override
    public ModulesLocataireLecture lecture() {
        return memoire;
    }

    @Override
    public LocataireId tenantInscrit() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        memoire.inscrire(locataire);
        return locataire;
    }
}
