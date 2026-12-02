package ca.vinaitsolution.vinamedic.intervention.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;

import java.util.Optional;

/** Modèles de note du tenant (VM-13). */
public interface ModeleNoteRepository {

    /**
     * @throws ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleDejaExistant un autre modèle du tenant porte ce code
     * @throws ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModelesComplets    le tenant compte déjà {@value ModeleNote#MODELES_MAXIMAUX} modèles
     */
    void ajouter(ModeleNote modele);

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente la version enregistrée n'est plus celle lue */
    void enregistrer(ModeleNote modele);

    Optional<ModeleNote> parId(LocataireId locataire, ModeleNoteId id);
}
