package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesDeclarationVue;

import java.util.Optional;

/**
 * Port publié aux déclarations externes (ST-07 c, A-15) : numéro de dossier (identifiant du patient rattaché à l'installation, le plus
 * ancien), date de naissance et code du sexe (catalogue désigné {@code patient.sexe}). L'appelant consigne la divulgation au journal de
 * consultation avant de transmettre. Vide : patient inconnu du tenant.
 */
public interface DonneesDeclarationPatient {

    /** Patient et installation en UUID textuels. */
    Optional<DonneesDeclarationVue> donnees(LocataireId locataire, String patient, Optional<String> installation);
}
