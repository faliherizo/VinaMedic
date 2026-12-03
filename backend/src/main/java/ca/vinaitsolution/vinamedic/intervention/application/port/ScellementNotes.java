package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;

/**
 * Scellement d'une forme canonique de note (ADR 0054, ADR 0061) : empreinte SHA-256 et sceau, par la clé de la plateforme ou par le
 * certificat de l'établissement, selon la stratégie du tenant ; sans toucher au domaine.
 */
public interface ScellementNotes {

    /** Scellé du tenant ; {@code CertificatInvalide} (409) s'il signe par un certificat absent ou hors de sa période de validité. */
    Scelle sceller(LocataireId locataire, String formeCanonique);

    /**
     * L'empreinte recalculée de cette forme canonique est-elle celle du scellé, et son sceau est-il valide pour sa clé ? La clé est
     * retrouvée par l'algorithme et l'identifiant du scellé (jamais par la stratégie courante du tenant).
     */
    boolean estIntegre(LocataireId locataire, String formeCanonique, Scelle scelle);
}
