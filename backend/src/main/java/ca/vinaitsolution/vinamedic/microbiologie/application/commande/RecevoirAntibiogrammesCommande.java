package ca.vinaitsolution.vinamedic.microbiologie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;

import java.util.Objects;

/** Recevoir les antibiogrammes d'un groupe OBR remis par {@code integration}. */
public record RecevoirAntibiogrammesCommande(LocataireId locataire, AntibiogrammesRecusVue recus) {

    public RecevoirAntibiogrammesCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(recus, "recus");
    }
}
