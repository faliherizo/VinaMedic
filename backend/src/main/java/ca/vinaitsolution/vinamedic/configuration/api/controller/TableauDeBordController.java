package ca.vinaitsolution.vinamedic.configuration.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.configuration.api.dto.TableauDeBordDemande;
import ca.vinaitsolution.vinamedic.configuration.api.dto.TableauDeBordReponse;
import ca.vinaitsolution.vinamedic.configuration.application.commande.DefinirTableauDeBordCommande;
import ca.vinaitsolution.vinamedic.configuration.application.commande.gestionnaire.DefinirTableauDeBordGestionnaire;
import ca.vinaitsolution.vinamedic.configuration.application.requete.LireTableauDeBordRequete;
import ca.vinaitsolution.vinamedic.configuration.application.requete.gestionnaire.LireTableauDeBordGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/** Composition du tableau de bord du tenant (MT-06 a, règles 3 et 5). */
@RestController
@RequestMapping("/api/v1/configuration/tableau-de-bord")
public class TableauDeBordController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireTableauDeBordGestionnaire lecture;
    private final DefinirTableauDeBordGestionnaire definition;

    public TableauDeBordController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireTableauDeBordGestionnaire lecture,
                                   DefinirTableauDeBordGestionnaire definition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.definition = definition;
    }

    @GetMapping
    public TableauDeBordReponse lire() {
        return lecture.traiter(new LireTableauDeBordRequete(contexte.locataireId()))
                .map(vue -> new TableauDeBordReponse(vue.indicateurs(), vue.disponibles(), vue.estParDefaut())).orElseThrow();
    }

    @PostMapping
    public ResponseEntity<Void> definir(@RequestBody TableauDeBordDemande demande) {
        List<String> indicateurs = Objects.requireNonNullElse(demande.indicateurs(), List.<String>of()).stream()
                .map(nom -> Objects.requireNonNullElse(nom, "")).toList();
        definition.traiter(new DefinirTableauDeBordCommande(contexte.locataireId(), indicateurs, utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
