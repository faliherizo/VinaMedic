package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinamedic.commun.application.vue.PersonneHabiliteeVue;

import java.util.Set;
import java.util.UUID;

/** Contrat du port publié des personnes habilitées contre la doublure en mémoire. */
class PersonnesHabiliteesMemoireTest implements PersonnesHabiliteesContrat {

    private final PersonnesHabiliteesMemoire memoire = new PersonnesHabiliteesMemoire();

    @Override
    public PersonnesHabilitees port() {
        return memoire;
    }

    @Override
    public UUID inscrire(LocataireId locataire, String nom, boolean estActif, Set<String> permissions) {
        UUID id = UUID.randomUUID();
        memoire.inscrire(new PersonnesHabiliteesMemoire.Compte(locataire, new PersonneHabiliteeVue(id, "sujet-" + id, nom), estActif,
                permissions));
        return id;
    }
}
