package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.JetonReinitialisation;

/** Jeton imprévisible du lien de réinitialisation et son empreinte, seule conservée. */
public interface GenerateurJetonReinitialisation {

    JetonReinitialisation nouveau();

    /** Empreinte stable du jeton (SHA-256 en production). */
    String empreinte(JetonReinitialisation jeton);
}
