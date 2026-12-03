package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CertificatVue;

import java.util.Optional;

/** Certificat courant de l'établissement déclaré au coffre pour le tenant (VM-13d, ADR 0061) ; jamais sa clé. */
public interface CertificatsEtablissement {

    Optional<CertificatVue> courant(LocataireId locataire);
}
