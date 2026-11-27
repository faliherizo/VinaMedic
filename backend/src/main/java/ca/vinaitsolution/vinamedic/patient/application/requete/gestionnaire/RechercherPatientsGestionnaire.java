package ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresLecturePatients;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresRecherchePatients;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.application.port.PatientLecture;
import ca.vinaitsolution.vinamedic.patient.application.port.TypesIdentifiantPatient;
import ca.vinaitsolution.vinamedic.patient.application.requete.RechercherPatientsRequete;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientResumeVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.VerificationIdentifiantVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.NomPatient;

import java.util.List;
import java.util.Optional;

/**
 * Recherche de patients (EF-025). Un identifiant recherché est réduit à son empreinte : la valeur saisie n'est jamais
 * comparée en clair. Une valeur invalide pour son type ne peut correspondre à personne : page vide.
 */
public class RechercherPatientsGestionnaire {

    static final int PREFIXE_MINIMAL = 2;
    static final String PREFIXE_TROP_COURT = "patient.recherche.nom-trop-court";

    private final PatientLecture patients;
    private final TypesIdentifiantPatient types;
    private final ChiffrementIdentifiants chiffrement;

    public RechercherPatientsGestionnaire(PatientLecture patients, TypesIdentifiantPatient types,
                                          ChiffrementIdentifiants chiffrement) {
        this.patients = patients;
        this.types = types;
        this.chiffrement = chiffrement;
    }

    public Page<PatientResumeVue> traiter(RechercherPatientsRequete requete) {
        CriteresRecherchePatients criteres = requete.criteres();
        Optional<String> prefixe = criteres.prefixeNom().map(NomPatient::normaliser);
        if (prefixe.filter(texte -> texte.length() < PREFIXE_MINIMAL).isPresent()) {
            throw ValidationEchouee.surLeChamp("nom", PREFIXE_TROP_COURT);
        }
        if (criteres.identifiant().isEmpty()) {
            return patients.rechercher(requete.locataire(), new CriteresLecturePatients(prefixe,
                    criteres.dateNaissance(), Optional.empty(), criteres.page()));
        }
        return empreinte(requete.locataire(), criteres.identifiant().get())
                .map(empreinte -> patients.rechercher(requete.locataire(), new CriteresLecturePatients(prefixe,
                        criteres.dateNaissance(), Optional.of(empreinte), criteres.page())))
                .orElseGet(() -> pageVide(criteres.page()));
    }

    private Optional<CriteresLecturePatients.Empreintes> empreinte(LocataireId locataire,
                                                                   CriteresRecherchePatients.Identifiant identifiant) {
        return types.verifier(locataire, identifiant.codeType(), identifiant.valeur())
                .filter(VerificationIdentifiantVue::estValide)
                .map(verification -> new CriteresLecturePatients.Empreintes(verification.type().ref(),
                        chiffrement.empreinte(locataire, verification.type().ref(), verification.valeurNormalisee())));
    }

    private static Page<PatientResumeVue> pageVide(CriteresRecherchePatients.Page page) {
        return new Page<>(List.of(), page.pagination().page(), page.pagination().taille(), 0);
    }
}
