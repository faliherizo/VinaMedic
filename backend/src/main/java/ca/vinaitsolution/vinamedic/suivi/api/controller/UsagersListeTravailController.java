package ca.vinaitsolution.vinamedic.suivi.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.suivi.api.dto.UsagerListeReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.UsagersListeTravailDemande;
import ca.vinaitsolution.vinamedic.suivi.api.dto.ValeursFiltresListeTravailReponse;
import ca.vinaitsolution.vinamedic.suivi.api.mappeur.ListesTravailApiMappeur;
import ca.vinaitsolution.vinamedic.suivi.api.traducteur.ListesTravailTraducteur;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ConsulterListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ExporterListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireValeursFiltresListeRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ConsulterListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ExporterListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireValeursFiltresListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.UUID;

/**
 * Usagers d'une liste (séquence S2, EF-09, EF-17) composés à la lecture : page triée et filtrée, export Excel ; renseignements de
 * santé, jamais mis en cache.
 */
@RestController
@RequestMapping(ListesTravailController.CHEMIN + "/{id}")
public class UsagersListeTravailController {

    private final ContexteLocataire contexte;
    private final ConsulterListeTravailGestionnaire consultation;
    private final ExporterListeTravailGestionnaire export;
    private final LireValeursFiltresListeGestionnaire valeursFiltres;

    public UsagersListeTravailController(ContexteLocataire contexte, ConsulterListeTravailGestionnaire consultation,
                                         ExporterListeTravailGestionnaire export, LireValeursFiltresListeGestionnaire valeursFiltres) {
        this.contexte = contexte;
        this.consultation = consultation;
        this.export = export;
        this.valeursFiltres = valeursFiltres;
    }

    @GetMapping("/usagers")
    @Operation(operationId = "consulterListeTravail", summary = "Usagers de la liste : localisation, parcours, alertes, suivi")
    public ResponseEntity<PageReponse<UsagerListeReponse>> consulter(@PathVariable UUID id,
                                                                     @ParameterObject @ModelAttribute UsagersListeTravailDemande demande) {
        PageReponse<UsagerListeReponse> page = ListesTravailApiMappeur.page(consultation.traiter(new ConsulterListeTravailRequete(
                contexte.locataireId(), new ListeTravailId(id), ListesTravailTraducteur.criteres(demande),
                ListesTravailTraducteur.pagination(demande))), ListesTravailApiMappeur::usager);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(page);
    }

    @GetMapping("/valeurs-filtres")
    @Operation(operationId = "lireValeursFiltresListeTravail",
            summary = "Médecins, motifs d'admission et spécialités des usagers de la liste, proposés à ses filtres")
    public ResponseEntity<ValeursFiltresListeTravailReponse> lireValeursFiltres(@PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ListesTravailApiMappeur.valeursFiltres(valeursFiltres
                .traiter(new LireValeursFiltresListeRequete(contexte.locataireId(), new ListeTravailId(id)))));
    }

    @GetMapping("/export")
    @Operation(operationId = "exporterListeTravail", summary = "Mêmes usagers, toutes les pages, en classeur Excel (format=xlsx)")
    public ResponseEntity<byte[]> exporter(@PathVariable UUID id, @ParameterObject @ModelAttribute UsagersListeTravailDemande demande) {
        return ListesTravailApiMappeur.fichier(export.traiter(new ExporterListeTravailRequete(contexte.locataireId(),
                new ListeTravailId(id), ListesTravailTraducteur.criteres(demande), Objects.requireNonNullElse(demande.format(), "xlsx"))));
    }
}
