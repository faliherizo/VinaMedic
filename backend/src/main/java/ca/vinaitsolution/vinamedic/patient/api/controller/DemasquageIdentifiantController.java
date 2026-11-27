package ca.vinaitsolution.vinamedic.patient.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.patient.api.dto.DemasquageDemande;
import ca.vinaitsolution.vinamedic.patient.api.dto.ValeurDemasqueeReponse;
import ca.vinaitsolution.vinamedic.patient.application.requete.DemasquerIdentifiantRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.DemasquerIdentifiantGestionnaire;
import ca.vinaitsolution.vinamedic.patient.domaine.exception.PatientIntrouvable;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Démasquage audité d'un identifiant (EF-026) ; réponse jamais mise en cache. */
@RestController
public class DemasquageIdentifiantController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final DemasquerIdentifiantGestionnaire demasquage;

    public DemasquageIdentifiantController(ContexteLocataire locataire, ContexteUtilisateur utilisateur,
                                           DemasquerIdentifiantGestionnaire demasquage) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.demasquage = demasquage;
    }

    @PostMapping("/api/v1/patients/{id}/identifiants/{identifiantId}/demasquage")
    public ResponseEntity<ValeurDemasqueeReponse> demasquer(@PathVariable UUID id, @PathVariable UUID identifiantId,
                                                            @RequestBody(required = false) DemasquageDemande demande) {
        DemasquerIdentifiantRequete.Cible cible = new DemasquerIdentifiantRequete.Cible(new PatientId(id),
                new IdentifiantPatientId(identifiantId));
        Optional<String> motif = Optional.ofNullable(demande).map(DemasquageDemande::motif);
        ValeurDemasqueeReponse valeur = demasquage
                .traiter(new DemasquerIdentifiantRequete(locataire.locataireId(), utilisateur.acteur(), cible, motif))
                .map(vue -> new ValeurDemasqueeReponse(vue.valeur()))
                .orElseThrow(PatientIntrouvable::new);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(valeur);
    }
}
