package ca.vinaitsolution.vinamedic.rapport.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;

import java.util.Optional;

/** Modèles de rapport du tenant. */
public interface ModeleRapportRepository {

    /**
     * @throws ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportExistant  code déjà pris dans le tenant
     * @throws ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModelesRapportComplets le tenant compte déjà 200 modèles
     */
    void ajouter(ModeleRapport modele);

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente la version enregistrée n'est plus celle lue */
    void enregistrer(ModeleRapport modele);

    Optional<ModeleRapport> parId(LocataireId locataire, ModeleRapportId id);
}
