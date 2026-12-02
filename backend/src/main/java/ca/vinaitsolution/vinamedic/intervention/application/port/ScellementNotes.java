package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;

/**
 * Scellement d'une forme canonique de note (ADR 0054) : empreinte SHA-256 et sceau de la plateforme. Remplaçable par l'infrastructure
 * à clés de l'établissement (Q-08) sans toucher au domaine.
 */
public interface ScellementNotes {

    Scelle sceller(String formeCanonique);

    /** L'empreinte recalculée de cette forme canonique est-elle celle du scellé, et son sceau est-il valide pour sa clé ? */
    boolean estIntegre(String formeCanonique, Scelle scelle);
}
