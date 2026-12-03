package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.intervention.api.dto.DepotReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.DepotsDemande;
import ca.vinaitsolution.vinamedic.intervention.api.mappeur.DepotsMappeur;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresDepots;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerDepotsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerDepotsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépôts des notes (VM-13c, ADR 0060) : la liste paginée, la plus ancienne d'abord (le système de l'établissement y prend les dépôts
 * à récupérer ; l'administration y suit les échecs), et les dépôts d'une note.
 */
@RestController
public class DepotsController {

    static final String CHEMIN = "/api/v1/intervention/depots";
    public static final String FILTRE_INVALIDE = "intervention.depot.filtre-invalide";

    private final ContexteLocataire contexte;
    private final ListerDepotsGestionnaire liste;

    public DepotsController(ContexteLocataire contexte, ListerDepotsGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerDepots", summary = "Dépôts des notes, filtrés par statut et stratégie, les plus anciens d'abord")
    public PageReponse<DepotReponse> lister(@ParameterObject @ModelAttribute DepotsDemande demande) {
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        CriteresDepots criteres = new CriteresDepots(valeur(StatutDepotDossier.values(), demande.statut(), "statut"),
                valeur(StrategieDepotDossier.values(), demande.strategie(), "strategie"));
        return DepotsMappeur.page(liste.traiter(new ListerDepotsRequete(contexte.locataireId(), criteres, pagination)));
    }

    @GetMapping(NotesController.NOTES + "/{id}/depots")
    @Operation(operationId = "listerDepotsNote", summary = "Dépôts d'une note, par version déposée")
    public List<DepotReponse> parNote(@PathVariable UUID id) {
        return liste.parNote(contexte.locataireId(), new NoteId(id)).stream().map(DepotsMappeur::depot).toList();
    }

    /** Filtre facultatif ; une valeur inconnue est refusée sur son champ (400). */
    private static <E extends Enum<E>> Optional<E> valeur(E[] valeurs, String saisie, String champ) {
        if (saisie == null || saisie.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(Arrays.stream(valeurs).filter(candidate -> candidate.name().equals(saisie)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp(champ, FILTRE_INVALIDE)));
    }
}
