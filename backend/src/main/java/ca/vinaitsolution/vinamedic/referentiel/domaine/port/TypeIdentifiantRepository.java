package ca.vinaitsolution.vinamedic.referentiel.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.TypeIdentifiantId;

import java.util.Optional;

/** Sauvegarde des types d'identifiant, toujours dans le tenant donné. */
public interface TypeIdentifiantRepository {

    /** @throws ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CodeTypeIdentifiantDejaUtilise si le code existe déjà */
    void ajouter(TypeIdentifiant type);

    void mettreAJour(TypeIdentifiant type);

    Optional<TypeIdentifiant> charger(LocataireId locataire, TypeIdentifiantId id);
}
