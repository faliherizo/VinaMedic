package ca.vinaitsolution.vinamedic.suivi.application.mappeur;

import ca.vinaitsolution.vinamedic.suivi.application.vue.EntreeListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;

/** Agrégats du module suivi → vues de lecture (VM-09). */
public final class ListesTravailMappeur {

    private ListesTravailMappeur() {
    }

    public static ListeTravailVue liste(ListeTravail liste) {
        return new ListeTravailVue(liste.id().valeur(), liste.nom().valeur(), liste.portee().nature().name(), liste.portee().unite(),
                liste.portee().specialite(), liste.revision().version().numero());
    }

    public static EntreeListeVue entree(EntreeListe entree) {
        return new EntreeListeVue(entree.usager().valeur(), entree.estRetiree(), entree.annotation().map(Annotation::texte),
                entree.revision().version().numero());
    }

    public static UsagerListeVue.EntreeVue entreeDuMembre(EntreeListe entree) {
        return new UsagerListeVue.EntreeVue(entree.revision().version().numero(), entree.annotation().map(Annotation::texte),
                entree.revision().le());
    }
}
