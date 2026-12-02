package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesNoteVue;

import java.util.Optional;

/**
 * Port publié à l'impression d'une note évolutive (VM-13, EF-16) : identité de l'usager, sexe, numéro de dossier (identifiant rattaché
 * à l'installation, le plus ancien) et identifiant du type désigné comme NAM, en clair. L'appelant a vérifié la permission et
 * consigné la divulgation au journal de consultation. Vide : usager inconnu du tenant.
 */
public interface DonneesNotePatient {

    /** Usager, installation et type d'identifiant d'assurance maladie en UUID textuels. */
    Optional<DonneesNoteVue> donnees(LocataireId locataire, String patient, Optional<String> installation,
                                     Optional<String> typeAssuranceMaladie);
}
