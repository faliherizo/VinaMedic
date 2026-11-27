package ca.vinaitsolution.vinamedic.referentiel.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.IdentifiantVerifieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.TypeIdentifiantVue;

import java.util.Optional;

/**
 * Port publié aux autres modules (le module patient) : vérifier une valeur selon le type configuré par le tenant, et lire la
 * politique d'un type. Les règles de validation restent dans ce module, à un seul endroit.
 */
public interface VerificationIdentifiants {

    /** Vide si le code ne désigne aucun type actif du tenant. */
    Optional<IdentifiantVerifieVue> verifier(LocataireId locataire, String codeType, String valeurSaisie);

    /** Type par son identifiant (UUID textuel), actif ou non : les identifiants déjà enregistrés restent lisibles. */
    Optional<TypeIdentifiantVue> type(LocataireId locataire, String typeIdentifiantId);
}
