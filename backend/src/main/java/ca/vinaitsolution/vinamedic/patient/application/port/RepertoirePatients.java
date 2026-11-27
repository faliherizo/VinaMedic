package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;

import java.util.List;

/**
 * Port publié aux autres modules (ST-01, ST-04) : existence, rapprochement d'identité par empreinte et inscription d'un patient transmis par un
 * système source. Aucune valeur d'identifiant ne transite ailleurs qu'en paramètre (jamais dans un journal ni une URL).
 */
public interface RepertoirePatients {

    /** Patients (UUID textuels) portant cette valeur exacte d'identifiant du type donné ; au plus deux (ambiguïté). */
    List<String> rapprocher(LocataireId locataire, String codeType, String valeur);

    /** Inscrit le patient et rend son identifiant (UUID textuel) ; refus métier propagé (validation, type inconnu…). */
    String inscrire(LocataireId locataire, PatientSourceVue patient);

    /** Le patient de cet identifiant (UUID textuel) existe-t-il dans le tenant (ST-04) ? */
    boolean existe(LocataireId locataire, String patientId);
}
