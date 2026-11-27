package ca.vinaitsolution.vinamedic.laboratoire.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.laboratoire.api.dto.ResultatReponse;
import ca.vinaitsolution.vinamedic.laboratoire.api.mappeur.LaboratoireMappeur;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.ListerResultatsRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.ListerResultatsGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Résultats de laboratoire d'un patient, avec l'historique de leurs versions (ST-01 bis, règle 9). */
@RestController
public class ResultatController {

    private final ContexteLocataire contexte;
    private final ListerResultatsGestionnaire liste;

    public ResultatController(ContexteLocataire contexte, ListerResultatsGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/patients/{id}/resultats")
    public PageReponse<ResultatReponse> lister(@PathVariable("id") UUID patientId, @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return LaboratoireMappeur.resultats(liste.traiter(new ListerResultatsRequete(contexte.locataireId(), patientId,
                new Pagination(page, taille))));
    }
}
