package ca.vinaitsolution.vinamedic.parcours.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.parcours.api.dto.ReadmissionsReponse;
import ca.vinaitsolution.vinamedic.parcours.api.mappeur.ReadmissionsMappeur;
import ca.vinaitsolution.vinamedic.parcours.application.requete.CalculerReadmissionsRequete;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.CalculerReadmissionsGestionnaire;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Taux de réadmission d'une installation (ST-18, A.4.11) : jours de sortie {@code debut} à {@code fin}, délai {@code delaiJours} (30 par
 * défaut), page du détail. Installation hors portée : comptes nuls.
 */
@RestController
public class ReadmissionsController {

    private final ContexteLocataire contexte;
    private final CalculerReadmissionsGestionnaire calcul;

    public ReadmissionsController(ContexteLocataire contexte, CalculerReadmissionsGestionnaire calcul) {
        this.contexte = contexte;
        this.calcul = calcul;
    }

    /** Période de sortie et délai, liés aux paramètres de même nom. */
    public record CriteresReadmissions(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin, Integer delaiJours, Integer page,
                                       Integer taille) {
    }

    @GetMapping("/api/v1/parcours/readmissions")
    public ReadmissionsReponse calculer(@RequestParam UUID installationId, @ParameterObject CriteresReadmissions demande) {
        Pagination pagination = new Pagination(demande.page() == null ? 1 : demande.page(),
                demande.taille() == null ? Pagination.TAILLE_PAR_DEFAUT : demande.taille());
        return calcul.traiter(new CalculerReadmissionsRequete(contexte.locataireId(), installationId, demande.debut(), demande.fin(),
                demande.delaiJours(), pagination)).map(ReadmissionsMappeur::reponse).orElseGet(() -> ReadmissionsMappeur.vide(demande.delaiJours(), pagination));
    }
}
