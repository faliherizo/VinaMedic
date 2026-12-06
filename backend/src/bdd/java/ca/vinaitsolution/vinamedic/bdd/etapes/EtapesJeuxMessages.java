package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.Api;
import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.bdd.socle.Profils;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Jeux de messages ADT d'eClinibase, Med-Urge et Stat-Urgence (EF-22, DV-2.21 ; VM-20) : connecteur configuré par l'API, messages
 * rejoués dans l'ordre, issue de chacun, état final des séjours. Jeu : {@code jeux-messages.json}.
 */
public class EtapesJeuxMessages {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("jeux-messages");
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final Monde monde;
    private final Api api;
    private final Profils profils;
    private final EtapesCommunes communes;
    private final List<String> issues = new ArrayList<>();

    public EtapesJeuxMessages(Monde monde, Api api, Profils profils, EtapesCommunes communes) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
        this.communes = communes;
    }

    @Étantdonné("la pilote configure le connecteur du système {texte} du jeu")
    public void configurer(String systeme) {
        JsonNode connecteur = systeme(systeme).get("connecteur");
        ObjectNode demande = JSON.createObjectNode().put("code", connecteur.get("code").asString()).put("nom", connecteur.get("nom").asString())
                .put("systemeSource", connecteur.get("systemeSource").asString())
                .put("installationId", monde.identifiant("installation " + connecteur.get("installation").asString()))
                .put("typeDossier", "DOSSIER").put("typeProvincial", "NAM");
        communes.creer(profils.jeton("pilote"), "/api/v1/integration/connecteurs", JSON.writeValueAsString(demande));
    }

    @Quand("le moteur d'interface transmet, dans l'ordre, le jeu de messages de {texte}")
    public void transmettre(String systeme) {
        int rang = 0;
        for (JsonNode message : systeme(systeme).get("messages")) {
            envoyer(systeme, message, ++rang);
            issues.add(monde.derniere().corps());
        }
    }

    @Quand("le moteur d'interface transmet le premier message de {texte} sans que son connecteur soit configuré")
    public void transmettreSansConnecteur(String systeme) {
        envoyer(systeme, systeme(systeme).get("messages").get(0), 1);
    }

    @Alors("chaque message du jeu de {texte} reçoit l'issue attendue")
    public void chaqueIssue(String systeme) {
        JsonNode messages = systeme(systeme).get("messages");
        assertThat(issues).hasSize(messages.size());
        for (int rang = 0; rang < issues.size(); rang++) {
            JsonNode attendu = messages.get(rang);
            String issue = issues.get(rang);
            assertThat(JsonPath.<String>read(issue, "$.statut")).as(attendu.get("evenement").asString() + " : " + issue)
                    .isEqualTo(attendu.get("statut").asString());
            if (attendu.has("motif")) {
                assertThat(JsonPath.<String>read(issue, "$.motif")).isEqualTo(attendu.get("motif").asString());
            }
        }
    }

    @Et("les séjours reçus de {texte} sont dans l'état attendu par le jeu")
    public void etatDesSejours(String systeme) {
        String patient = ContexteBdd.base().sql("SELECT id::text FROM patient.patient WHERE locataire_id = :locataire")
                .param("locataire", monde.locataire()).query(String.class).single();
        api.lire(profils.jeton("pharmacienne ATB"), "/api/v1/patients/" + patient + "/sejours");
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        for (Map.Entry<String, JsonNode> attendu : systeme(systeme).get("sejours").properties()) {
            String sejour = "$[?(@.numeroVisite == '" + attendu.getKey() + "')]";
            assertThat(etat(corps, sejour)).as(attendu.getKey()).isEqualTo(attendu.getValue().asString());
        }
    }

    /** ANNULE : admission annulée (A11) ; SORTI : sortie effective ; PRESENT : localisé dans une unité. */
    private static String etat(String corps, String sejour) {
        if (!JsonPath.<List<Object>>read(corps, sejour + ".mouvements[0].annuleLe").stream().allMatch(Objects::isNull)) {
            return "ANNULE";
        }
        return JsonPath.<List<Object>>read(corps, sejour + ".sortiLe").stream().anyMatch(Objects::nonNull) ? "SORTI" : "PRESENT";
    }

    private void envoyer(String systeme, JsonNode message, int rang) {
        JsonNode jeu = systeme(systeme);
        String texte = Hl7Fabrique.adt(message.get("evenement").asString(), jeu.get("connecteur").get("code").asString() + "-" + rang)
                .identifiants(jeu.get("identifiants").asString()).visite(message.get("visite").asString())
                .unite(message.get("unite").asString()).emetteur(jeu.get("emetteur").asString()).texte(message.get("moment").asString());
        api.envoyerTexte(profils.jeton("moteur d'interface"), "/api/v1/integration/connecteurs/" + jeu.get("connecteur").get("code").asString()
                + "/messages", texte);
    }

    private static JsonNode systeme(String systeme) {
        return JEU.noeud("/systemes/" + systeme);
    }
}
