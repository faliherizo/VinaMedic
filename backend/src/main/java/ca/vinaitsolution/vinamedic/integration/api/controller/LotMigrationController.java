package ca.vinaitsolution.vinamedic.integration.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.integration.api.dto.LotMigrationDemande;
import ca.vinaitsolution.vinamedic.integration.api.dto.LotMigrationReponse;
import ca.vinaitsolution.vinamedic.integration.api.mappeur.IntegrationMappeur;
import ca.vinaitsolution.vinamedic.integration.application.commande.ChargerLotMigrationCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ChargerLotMigrationGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerLotsMigrationRequete;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerLotsMigrationGestionnaire;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lots de migration (ST-10, ADR 0023) : chargement d'un fichier de messages HL7 et rapports de réconciliation. */
@RestController
public class LotMigrationController {

    private final ContexteLocataire contexte;
    private final ChargerLotMigrationGestionnaire chargement;
    private final ListerLotsMigrationGestionnaire liste;

    public LotMigrationController(ContexteLocataire contexte, ChargerLotMigrationGestionnaire chargement, ListerLotsMigrationGestionnaire liste) {
        this.contexte = contexte;
        this.chargement = chargement;
        this.liste = liste;
    }

    @PostMapping("/api/v1/integration/connecteurs/{code}/lots")
    @ResponseStatus(HttpStatus.CREATED)
    public LotMigrationReponse charger(@PathVariable String code, @RequestBody LotMigrationDemande demande) {
        return IntegrationMappeur.lot(chargement.traiter(new ChargerLotMigrationCommande(contexte.locataireId(), code, demande.contenu())));
    }

    @GetMapping("/api/v1/integration/lots")
    public PageReponse<LotMigrationReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return IntegrationMappeur.lots(liste.traiter(new ListerLotsMigrationRequete(contexte.locataireId(), new Pagination(page, taille))));
    }
}
