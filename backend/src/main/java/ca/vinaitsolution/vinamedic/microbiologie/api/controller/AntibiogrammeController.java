package ca.vinaitsolution.vinamedic.microbiologie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.AntibiogrammeReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.mappeur.MicrobiologieMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.ListerAntibiogrammesRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.ListerAntibiogrammesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Antibiogrammes d'un usager, avec l'historique de leurs versions (VM-05, CA-7). */
@RestController
public class AntibiogrammeController {

    private final ContexteLocataire contexte;
    private final ListerAntibiogrammesGestionnaire liste;

    public AntibiogrammeController(ContexteLocataire contexte, ListerAntibiogrammesGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/patients/{id}/antibiogrammes")
    @Operation(operationId = "listerAntibiogrammesPatient")
    public PageReponse<AntibiogrammeReponse> lister(@PathVariable("id") UUID patientId,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return MicrobiologieMappeur.antibiogrammes(liste.traiter(new ListerAntibiogrammesRequete(contexte.locataireId(), patientId,
                new Pagination(page, taille))));
    }
}
