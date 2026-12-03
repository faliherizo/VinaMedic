package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;

/**
 * Un scelleur par stratégie de signature (VM-13e, ADR 0062), inscrit au registre {@code ScellementParStrategieAdaptateur} : une
 * stratégie de plus s'ajoute par une implémentation, sans toucher à l'aiguilleur.
 */
public interface ScelleurNotes {

    StrategieSignature strategie();

    /** Ce scellé a-t-il été produit par ce scelleur (son algorithme) ? La vérification suit le scellé, jamais la stratégie courante. */
    boolean reconnait(Scelle scelle);

    Scelle sceller(LocataireId locataire, String formeCanonique);

    boolean estIntegre(LocataireId locataire, String formeCanonique, Scelle scelle);

    /** Rien si le tenant peut signer par ce scelleur ; sinon l'exception métier qui dit pourquoi. */
    void exigerDisponible(LocataireId locataire);
}
