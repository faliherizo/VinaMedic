package ca.vinaitsolution.vinamedic.patient.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Tri;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.commande.CreerPatientCommande;
import ca.vinaitsolution.vinamedic.patient.application.commande.gestionnaire.CreerPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.critere.ChampTriPatient;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresRecherchePatients;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.requete.ConsulterPatientRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.RechercherPatientsRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.ConsulterPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.RechercherPatientsGestionnaire;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémente le port publié en déléguant aux cas d'utilisation du module (recherche par empreinte, création). */
@Component
public class RepertoirePatientsAdaptateur implements RepertoirePatients {

    /** Deux résultats suffisent à constater une ambiguïté (ST-01, règle 4). */
    static final int AMBIGUITE = 2;

    private final RechercherPatientsGestionnaire recherche;
    private final CreerPatientGestionnaire creation;
    private final ConsulterPatientGestionnaire consultation;

    public RepertoirePatientsAdaptateur(RechercherPatientsGestionnaire recherche, CreerPatientGestionnaire creation,
                                        ConsulterPatientGestionnaire consultation) {
        this.recherche = recherche;
        this.creation = creation;
        this.consultation = consultation;
    }

    @Override
    public boolean existe(LocataireId locataire, String patientId) {
        return consultation.traiter(new ConsulterPatientRequete(locataire, new PatientId(UUID.fromString(patientId))))
                .isPresent();
    }

    @Override
    public List<String> rapprocher(LocataireId locataire, String codeType, String valeur) {
        CriteresRecherchePatients criteres = new CriteresRecherchePatients(Optional.empty(), Optional.empty(),
                Optional.of(new CriteresRecherchePatients.Identifiant(codeType, valeur)),
                new CriteresRecherchePatients.Page(new Pagination(1, AMBIGUITE), new Tri<>(ChampTriPatient.NOM, false)));
        return recherche.traiter(new RechercherPatientsRequete(locataire, criteres)).elements().stream()
                .map(patient -> patient.id().toString()).toList();
    }

    @Override
    public String inscrire(LocataireId locataire, PatientSourceVue patient) {
        return creation.traiter(new CreerPatientCommande(locataire, patient.nom(), patient.prenom(), patient.dateNaissance(),
                patient.identifiants().stream().map(identifiant -> new CreerPatientCommande.Identifiant(identifiant.codeType(),
                        identifiant.installationId().map(UUID::fromString), identifiant.valeur())).toList(),
                patient.sexe().map(sexe -> new CreerPatientCommande.Transmis(sexe.systemeSource(), sexe.code()))))
                .valeur().toString();
    }
}
