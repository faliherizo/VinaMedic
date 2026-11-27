package ca.vinaitsolution.vinamedic.parcours.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.parcours.api.dto.SejourReponse;
import ca.vinaitsolution.vinamedic.parcours.application.requete.ListerSejoursRequete;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.ListerSejoursGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Séjours d'un patient et leur chronologie (ST-01 ; enrichi par ST-04). */
@RestController
public class SejourController {

    private final ContexteLocataire contexte;
    private final ListerSejoursGestionnaire liste;

    public SejourController(ContexteLocataire contexte, ListerSejoursGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/patients/{id}/sejours")
    @ReferentielBorne
    public List<SejourReponse> lister(@PathVariable UUID id) {
        return liste.traiter(new ListerSejoursRequete(contexte.locataireId(), new PatientRef(id))).stream()
                .map(sejour -> new SejourReponse(sejour.id(), sejour.installationId(), sejour.numeroVisite(), sejour.admisLe(),
                        sejour.etat().sortiLe().orElse(null), sejour.etat().uniteCourante().orElse(null), sejour.mouvements()
                        .stream().map(mouvement -> new SejourReponse.MouvementReponse(mouvement.uniteId(), mouvement.debut(),
                                mouvement.nature(), mouvement.annuleLe().orElse(null))).toList(), clinique(sejour.clinique())))
                .toList();
    }

    static SejourReponse.CliniqueReponse clinique(CliniqueVue clinique) {
        return new SejourReponse.CliniqueReponse(clinique.medecinTraitant().map(medecin -> new SejourReponse.Medecin(medecin.code(),
                medecin.nom())).orElse(null), clinique.specialite().map(SejourController::code).orElse(null),
                clinique.raisonAdmission().map(SejourController::code).orElse(null), clinique.diagnostic().map(diagnostic ->
                new SejourReponse.Diagnostic(diagnostic.code(), diagnostic.libelle(), diagnostic.systeme())).orElse(null));
    }

    private static SejourReponse.Code code(CliniqueVue.CodeVue code) {
        return new SejourReponse.Code(code.code(), code.libelles());
    }
}
