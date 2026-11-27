package ca.vinaitsolution.vinamedic.patient.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.api.dto.IdentifiantMasqueReponse;
import ca.vinaitsolution.vinamedic.patient.api.dto.IdentifiantSaisiDemande;
import ca.vinaitsolution.vinamedic.patient.api.dto.NouveauPatientDemande;
import ca.vinaitsolution.vinamedic.patient.api.dto.ParametresPatientReponse;
import ca.vinaitsolution.vinamedic.patient.api.dto.PatientReponse;
import ca.vinaitsolution.vinamedic.patient.api.dto.PatientResumeReponse;
import ca.vinaitsolution.vinamedic.patient.application.commande.CreerPatientCommande;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentifiantMasqueVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientResumeVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.ParametresPatientVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientVue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Conversion de structure DTO ⇄ commande/vue. */
public final class PatientMappeur {

    private PatientMappeur() {
    }

    public static CreerPatientCommande commande(LocataireId locataire, NouveauPatientDemande demande) {
        List<CreerPatientCommande.Identifiant> identifiants = Objects.requireNonNullElse(demande.identifiants(),
                        List.<IdentifiantSaisiDemande>of()).stream()
                .map(saisi -> new CreerPatientCommande.Identifiant(saisi.codeType(),
                        Optional.ofNullable(saisi.installationId()), saisi.valeur()))
                .toList();
        return new CreerPatientCommande(locataire, demande.nom(), demande.prenom(), demande.dateNaissance(),
                identifiants, Optional.ofNullable(demande.sexeId()).map(CreerPatientCommande.Choisi::new));
    }

    public static PatientReponse reponse(PatientVue vue) {
        return new PatientReponse(vue.id(), vue.nom(), vue.prenom(), vue.dateNaissance(), vue.etatIdentite(),
                vue.identifiants().stream().map(PatientMappeur::identifiant).toList(), vue.sexeId().orElse(null));
    }

    public static PageReponse<PatientResumeReponse> page(Page<PatientResumeVue> page) {
        return new PageReponse<>(page.elements().stream().map(PatientMappeur::resume).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    private static PatientResumeReponse resume(PatientResumeVue vue) {
        return new PatientResumeReponse(vue.id(), vue.nom(), vue.prenom(), vue.dateNaissance(), vue.etatIdentite());
    }

    private static IdentifiantMasqueReponse identifiant(IdentifiantMasqueVue vue) {
        return new IdentifiantMasqueReponse(vue.id(), vue.typeIdentifiantId(), vue.installationId().orElse(null),
                vue.valeurMasquee());
    }

    public static ParametresPatientReponse parametres(ParametresPatientVue vue) {
        return new ParametresPatientReponse(vue.catalogueSexesId().orElse(null), vue.catalogues().stream()
                .map(catalogue -> new ParametresPatientReponse.Catalogue(catalogue.id(), catalogue.code(), catalogue.libelles())).toList(),
                vue.sexes().stream().map(valeur -> new ParametresPatientReponse.Valeur(valeur.id(), valeur.code(), valeur.libelles(),
                        valeur.effetDu(), valeur.estEnVigueur())).toList());
    }
}
