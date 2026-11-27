package ca.vinaitsolution.vinamedic.patient.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.patient.application.commande.CreerPatientCommande;
import ca.vinaitsolution.vinamedic.patient.application.port.InstallationsPatient;
import ca.vinaitsolution.vinamedic.patient.application.port.TypesIdentifiantPatient;
import ca.vinaitsolution.vinamedic.patient.application.vue.VerificationIdentifiantVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.DateNaissance;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.EtatCivil;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.NomPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.SexeRef;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Valide toute la demande en une passe : état civil, puis chaque identifiant contre le type configuré par le tenant
 * (existence, activité, validité de la valeur, portée). Les règles de validation restent dans le module referentiel.
 */
public class CreerPatientValidator {

    static final String TYPE_INCONNU = "patient.identifiant.type-inconnu";
    static final String VALEUR_INVALIDE = "referentiel.identifiant.valeur-invalide";
    static final String INSTALLATION_REQUISE = "patient.identifiant.installation-requise";
    static final String INSTALLATION_INTERDITE = "patient.identifiant.installation-interdite";
    static final String INSTALLATION_INCONNUE = "patient.identifiant.installation-inconnue";

    private final TypesIdentifiantPatient types;
    private final InstallationsPatient installations;
    private final Horloge horloge;
    private final SexeValidator sexes;

    public CreerPatientValidator(TypesIdentifiantPatient types, InstallationsPatient installations, Horloge horloge,
                                 SexeValidator sexes) {
        this.types = types;
        this.installations = installations;
        this.horloge = horloge;
        this.sexes = sexes;
    }

    public CreationPatientValidee valider(CreerPatientCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<NomPatient> nom = erreurs.champ(() -> new NomPatient(commande.nom(), commande.prenom()));
        Optional<DateNaissance> naissance = erreurs.champ(() -> DateNaissance.au(commande.dateNaissance(),
                horloge.aujourdhui()));
        List<CreationPatientValidee.Identifiant> identifiants = new ArrayList<>();
        for (int rang = 0; rang < commande.identifiants().size(); rang++) {
            identifiant(commande, rang, erreurs).ifPresent(identifiants::add);
        }
        Optional<SexeRef> sexe = sexes.valider(commande.locataire(), commande.sexe(), erreurs);
        erreurs.verifier();
        return new CreationPatientValidee(new EtatCivil(nom.orElseThrow(), naissance.orElseThrow(), sexe), identifiants);
    }

    private Optional<CreationPatientValidee.Identifiant> identifiant(CreerPatientCommande commande, int rang,
                                                                     ErreursValidation erreurs) {
        CreerPatientCommande.Identifiant saisi = commande.identifiants().get(rang);
        String chemin = "identifiants[" + rang + "].";
        Optional<VerificationIdentifiantVue> verification = types.verifier(commande.locataire(), saisi.codeType(),
                saisi.valeur());
        if (verification.isEmpty()) {
            erreurs.ajouter(chemin + "codeType", TYPE_INCONNU);
            return Optional.empty();
        }
        return conforme(verification.get(), saisi, chemin, erreurs)
                .filter(valide -> installationActive(commande, valide, chemin, erreurs));
    }

    /** MT-03, CA-5 : une portée « installation » désigne une installation existante et active du tenant. */
    private boolean installationActive(CreerPatientCommande commande, CreationPatientValidee.Identifiant identifiant,
                                       String chemin, ErreursValidation erreurs) {
        boolean active = identifiant.installation()
                .map(installation -> installations.estActive(commande.locataire(), installation))
                .orElse(true);
        if (!active) {
            erreurs.ajouter(chemin + "installation", INSTALLATION_INCONNUE);
        }
        return active;
    }

    private static Optional<CreationPatientValidee.Identifiant> conforme(VerificationIdentifiantVue verification,
                                                                        CreerPatientCommande.Identifiant saisi,
                                                                        String chemin, ErreursValidation erreurs) {
        boolean exigeInstallation = verification.type().exigeInstallation();
        boolean conforme = true;
        if (!verification.estValide()) {
            erreurs.ajouter(chemin + "valeur", VALEUR_INVALIDE);
            conforme = false;
        }
        if (exigeInstallation != saisi.installation().isPresent()) {
            erreurs.ajouter(chemin + "installation", exigeInstallation ? INSTALLATION_REQUISE : INSTALLATION_INTERDITE);
            conforme = false;
        }
        return conforme ? Optional.of(new CreationPatientValidee.Identifiant(verification.type(),
                saisi.installation().map(InstallationRef::new), verification.valeurNormalisee())) : Optional.empty();
    }
}
