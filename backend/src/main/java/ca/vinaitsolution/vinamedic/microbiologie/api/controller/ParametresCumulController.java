package ca.vinaitsolution.vinamedic.microbiologie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.DefinitionParametresCumulDemande;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.ParametresCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.mappeur.CumulMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.DefinirParametresCumulCommande;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.DefinirParametresCumulGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireParametresCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LireParametresCumulGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/**
 * Paramètres de l'antibiogramme cumulé du tenant (VM-14) : seuil minimal et spécimens de dépistage, versions en ajout seul sous le
 * verrou optimiste commun (ADR 0040) : la lecture rend {@code ETag}, la définition exige {@code If-Match}.
 */
@RestController
@RequestMapping("/api/v1/microbiologie/parametres-cumul")
public class ParametresCumulController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresCumulGestionnaire lecture;
    private final DefinirParametresCumulGestionnaire definition;

    public ParametresCumulController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                     LireParametresCumulGestionnaire lecture, DefinirParametresCumulGestionnaire definition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    @Operation(operationId = "lireParametresCumul")
    public ResponseEntity<ParametresCumulReponse> lire() {
        ParametresCumulReponse parametres = CumulMappeur.parametres(lecture.traiter(new LireParametresCumulRequete(
                contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping
    @Operation(operationId = "definirParametresCumul", summary = "Seuil et spécimens de dépistage, sur la version lue (If-Match)")
    public ResponseEntity<Void> definir(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                description = "Version lue (ETag), étiquette forte : \"3\"")
                                        // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                        @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                        @RequestBody DefinitionParametresCumulDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = definition.traiter(new DefinirParametresCumulCommande(contexte.locataireId(),
                Optional.ofNullable(demande.seuilMinimal()), Optional.ofNullable(demande.specimensDepistage()).orElse(List.of()),
                versionLue, utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
