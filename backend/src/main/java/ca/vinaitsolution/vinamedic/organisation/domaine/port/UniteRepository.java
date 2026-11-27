package ca.vinaitsolution.vinamedic.organisation.domaine.port;

import ca.vinaitsolution.vinamedic.organisation.domaine.entite.Unite;

public interface UniteRepository {

    /** @throws ca.vinaitsolution.vinamedic.organisation.domaine.exception.CodeDejaUtilise si le code est pris dans l'installation */
    void ajouter(Unite unite);
}
