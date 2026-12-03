package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ParametresNotesDemande;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ParametresNotesReponse;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirParametresNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireParametresNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ParametresNotesVue;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Paramètres des notes du tenant (VM-13, EF-16) : type d'identifiant imprimé comme NAM. */
@RestController
public class ParametresNotesController {

    static final String CHEMIN = "/api/v1/intervention/parametres-notes";

    private final ContexteLocataire contexte;
    private final LireParametresNotesGestionnaire lecture;
    private final DefinirParametresNotesGestionnaire designation;

    public ParametresNotesController(ContexteLocataire contexte, LireParametresNotesGestionnaire lecture,
                                     DefinirParametresNotesGestionnaire designation) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.designation = designation;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "lireParametresNotes", summary = "Paramètres des notes (NAM imprimé, dépôt, signature)")
    public ParametresNotesReponse lire() {
        ParametresNotesVue vue = lecture.traiter(contexte.locataireId());
        return new ParametresNotesReponse(vue.typeAssuranceMaladie().orElse(null), vue.strategieDepot(), vue.destinationDepot()
                .map(cible -> new ParametresNotesReponse.DestinationDepotReponse(cible.hote(), cible.port(), cible.estTls())).orElse(null),
                vue.signature().strategie(), vue.signature().certificat().map(certificat -> new ParametresNotesReponse.CertificatReponse(
                        certificat.sujet(), certificat.emetteur(), certificat.valideDu(), certificat.valideAu(), certificat.empreinte()))
                .orElse(null), vue.signature().vinaSign().map(application -> new ParametresNotesReponse.VinaSignReponse(
                        application.serveur(), application.clientId())).orElse(null));
    }

    @PutMapping(CHEMIN)
    @Operation(operationId = "definirParametresNotes", summary = "Désigner le type d'identifiant imprimé comme NAM")
    public ResponseEntity<Void> definir(@RequestBody ParametresNotesDemande demande) {
        designation.traiter(new DefinirParametresNotesCommande(contexte.locataireId(),
                Optional.ofNullable(demande.typeAssuranceMaladie()).map(UUID::toString)));
        return ResponseEntity.noContent().build();
    }
}
