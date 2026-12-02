package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ModeleNoteDemande;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ModeleNoteReponse;
import ca.vinaitsolution.vinamedic.intervention.api.mappeur.NotesMappeur;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CreerModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.CreerModeleNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerModelesNotesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Modèles de note du tenant (VM-13, EF-14) : liste et création. */
@RestController
public class ModelesNotesController {

    static final String CHEMIN = "/api/v1/intervention/modeles-notes";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerModelesNotesGestionnaire liste;
    private final CreerModeleNoteGestionnaire creation;

    public ModelesNotesController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerModelesNotesGestionnaire liste,
                                  CreerModeleNoteGestionnaire creation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.creation = creation;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerModelesNotes", summary = "Modèles de note du tenant, par code (au plus 200)")
    public List<ModeleNoteReponse> lister() {
        return liste.traiter(contexte.locataireId()).stream().map(NotesMappeur::modele).toList();
    }

    @PostMapping(CHEMIN)
    @Operation(operationId = "creerModeleNote", summary = "Créer un modèle de note")
    public ResponseEntity<Void> creer(@RequestBody ModeleNoteDemande demande) {
        CreerModeleNoteGestionnaire.Cree cree = creation.traiter(new CreerModeleNoteCommande(contexte.locataireId(), demande.code(),
                saisie(demande), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + cree.id().valeur())).eTag(VersionTraducteur.etiquette(cree.version()))
                .build();
    }

    static CreerModeleNoteCommande.SaisieModele saisie(ModeleNoteDemande demande) {
        return new CreerModeleNoteCommande.SaisieModele(Optional.ofNullable(demande.libelles()).orElse(Map.of()), demande.typeDocument(),
                demande.corps(), Boolean.TRUE.equals(demande.estActif()));
    }
}
