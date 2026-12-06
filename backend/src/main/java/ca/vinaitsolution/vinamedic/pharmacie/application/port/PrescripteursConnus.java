package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;

import java.util.List;

/**
 * Port publié à {@code rapport} (VM-18, EF-04) : médecins prescripteurs transmis par la pharmacie (ORC-12) dans le tenant, chacun
 * une fois, sous le dernier nom reçu, dans l'ordre des identifiants, au plus {@code limite}. Valeurs proposées au filtre « médecin »
 * des rapports ; aucune donnée d'usager.
 */
public interface PrescripteursConnus {

    List<PrescripteurVue> prescripteurs(LocataireId locataire, int limite);
}
