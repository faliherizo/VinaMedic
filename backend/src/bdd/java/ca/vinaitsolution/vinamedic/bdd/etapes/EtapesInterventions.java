package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Interventions typées, suivi daté, historique immuable, alerte traitée (VM-12 : EF-13 ; EF-03, EF-11, EF-34). Jeu :
 * {@code interventions.json} (profils de la matrice des opérations par rôle, saisies). Les écritures passent par l'API réelle,
 * {@code If-Match} compris ; seuls le paramétrage (catalogues, usager) et l'alerte émise sont posés directement.
 */
public class EtapesInterventions {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("interventions");
    private static final String INTERVENTIONS = "/api/v1/intervention/interventions";
    private final Monde monde;
    private final MockMvc mvc;
    private final RegleRepository regles;
    private final AlerteRepository alertes;
    private final UUID patient = UUID.randomUUID();

    public EtapesInterventions(Monde monde, MockMvc mvc, RegleRepository regles, AlerteRepository alertes) {
        this.monde = monde;
        this.mvc = mvc;
        this.regles = regles;
        this.alertes = alertes;
    }

    private String jeton(String profil) {
        List<String> permissions = new ArrayList<>();
        JEU.noeud("/profils/" + profil).forEach(permission -> permissions.add(permission.asString()));
        return Jetons.porteur(monde.locataire(), permissions.toArray(String[]::new));
    }

    private Monde.Reponse executer(MockHttpServletRequestBuilder requete, String jeton, String version) {
        try {
            MockHttpServletRequestBuilder avecJeton = requete.header(HttpHeaders.AUTHORIZATION, jeton);
            var resultat = mvc.perform(version == null ? avecJeton : avecJeton.header(HttpHeaders.IF_MATCH, version)).andReturn()
                    .getResponse();
            Monde.Reponse reponse = new Monde.Reponse(resultat.getStatus(), resultat.getContentAsString(StandardCharsets.UTF_8),
                    String.valueOf(resultat.getContentType()), "");
            monde.repondu(reponse);
            return reponse;
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }

    private Monde.Reponse envoyer(String jeton, String chemin, String version, ObjectNode corps) {
        return executer(post(chemin).contentType(MediaType.APPLICATION_JSON).content(corps.toString()), jeton, version);
    }

    private ObjectNode intervention(String type, String alerte) {
        ObjectNode corps = JsonNodeFactory.instance.objectNode().put("patientId", patient.toString()).put("type", type)
                .put("recommandation", JEU.texte("/intervention/recommandation"));
        return alerte == null ? corps : corps.put("alerteId", alerte);
    }

    private String lue(String jeton) {
        return executer(get(INTERVENTIONS + "/" + monde.identifiant("intervention")), jeton, null).corps();
    }

    @Étantdonné("les types et les résultats d'intervention désignés par l'organisme")
    public void lesCataloguesDesignes() {
        Jetons.inscrire(monde.locataire());
        new DonneesInterventionEssai(ContexteBdd.base(), monde.locataire()).catalogues();
    }

    @Et("un usager inscrit")
    public void unUsagerInscrit() {
        new DonneesInterventionEssai(ContexteBdd.base(), monde.locataire()).usager(patient);
    }

    @Étantdonné("une alerte ouverte pour l'usager")
    public void uneAlerteOuverte() {
        LocataireId locataire = new LocataireId(monde.locataire());
        RegleDepistage regle = DecisionFabrique.approuvee(locataire, "DUREE", DecisionFabrique.dureeMax(7, DecisionFabrique.AUJOURDHUI));
        regles.ajouter(regle);
        Alerte alerte = DecisionFabrique.alerte(locataire, new PatientRef(patient), regle.id());
        alertes.ajouter(alerte);
        monde.retenir("alerte", alerte.id().valeur().toString());
    }

    @Et("{texte} marque l'alerte vue")
    public void marquerVue(String profil) {
        Monde.Reponse reponse = envoyer(jeton(profil), "/api/v1/decision/alertes/" + monde.identifiant("alerte") + "/vue", "\"0\"",
                JsonNodeFactory.instance.objectNode());
        assertThat(reponse.statut()).as(reponse.corps()).isEqualTo(204);
    }

    @Étantdonné("une intervention consignée pour l'usager")
    public void uneInterventionConsignee() {
        consigner("pharmacienne ATB");
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(201);
    }

    @Quand("{texte} consigne une intervention pour l'usager")
    public void consigner(String profil) {
        Monde.Reponse reponse = envoyer(jeton(profil), INTERVENTIONS, null, intervention(JEU.texte("/intervention/type"), null));
        retenirSiCreee(reponse);
    }

    @Quand("{texte} consigne une intervention de type {texte} pour l'usager")
    public void consignerDuType(String profil, String type) {
        envoyer(jeton(profil), INTERVENTIONS, null, intervention(type, null));
    }

    @Quand("{texte} consigne une intervention en réponse à l'alerte, sur la version lue")
    public void consignerEnReponse(String profil) {
        retenirSiCreee(envoyer(jeton(profil), INTERVENTIONS, "\"0\"", intervention(JEU.texte("/intervention/type"),
                monde.identifiant("alerte"))));
    }

    private void retenirSiCreee(Monde.Reponse reponse) {
        monde.retenir("intervention", reponse.statut() == 201 ? JsonPath.read(reponse.corps(), "$.id") : "aucune");
    }

    @Quand("{texte} ajoute un suivi daté d'aujourd'hui avec le résultat {texte}")
    public void suivre(String profil, String resultat) {
        ObjectNode corps = JsonNodeFactory.instance.objectNode().put("date", LocalDate.now(ZoneId.of("America/Toronto")).toString())
                .put("commentaire", JEU.texte("/suivi/commentaire")).put("resultat", resultat);
        envoyer(jeton(profil), INTERVENTIONS + "/" + monde.identifiant("intervention") + "/suivis", "\"0\"", corps);
    }

    @Quand("{texte} corrige le type de l'intervention avec le motif du jeu")
    public void corriger(String profil) {
        envoyer(jeton(profil), INTERVENTIONS + "/" + monde.identifiant("intervention") + "/corrections", "\"0\"",
                JsonNodeFactory.instance.objectNode().put("motif", JEU.texte("/correction/motif")).put("type", JEU.texte("/correction/type")));
    }

    @Quand("{texte} corrige le type de l'intervention sans motif")
    public void corrigerSansMotif(String profil) {
        envoyer(jeton(profil), INTERVENTIONS + "/" + monde.identifiant("intervention") + "/corrections", "\"0\"",
                JsonNodeFactory.instance.objectNode().put("type", JEU.texte("/correction/type")));
    }

    @Quand("{texte} d'un autre tenant ouvre l'intervention")
    public void ouvrirAilleurs(String profil) {
        List<String> permissions = new ArrayList<>();
        JEU.noeud("/profils/" + profil).forEach(permission -> permissions.add(permission.asString()));
        executer(get(INTERVENTIONS + "/" + monde.identifiant("intervention")), Jetons.porteur(UUID.randomUUID(),
                permissions.toArray(String[]::new)), null);
    }

    @Et("l'intervention est de type {texte} et en attente de réponse")
    public void typeEtEnAttente(String type) {
        String corps = lue(jeton("conseillère PCI"));
        assertThat(JsonPath.<String>read(corps, "$.type.code")).isEqualTo(type);
        assertThat((Object) JsonPath.read(corps, "$.resultat")).isNull();
    }

    @Et("l'alerte est {texte}")
    public void lAlerteEst(String etat) {
        String corps = executer(get("/api/v1/decision/alertes/" + monde.identifiant("alerte")), jeton("conseillère PCI"), null).corps();
        assertThat(JsonPath.<String>read(corps, "$.etat")).isEqualTo(etat);
    }

    @Et("aucune intervention n'est consignée")
    public void aucuneIntervention() {
        String corps = executer(get(INTERVENTIONS), jeton("conseillère PCI"), null).corps();
        assertThat(JsonPath.<Integer>read(corps, "$.total")).isZero();
    }

    @Et("le résultat courant de l'intervention est {texte}")
    public void resultatCourant(String resultat) {
        assertThat(JsonPath.<String>read(lue(jeton("conseillère PCI")), "$.resultat.code")).isEqualTo(resultat);
    }

    @Et("l'historique compte {int} entrées")
    public void historique(int entrees) {
        assertThat(JsonPath.<List<Object>>read(lue(jeton("conseillère PCI")), "$.historique")).hasSize(entrees);
    }

    @Et("l'intervention est de type {texte} et sa consignation garde le type {texte}")
    public void typeCorrige(String type, String initial) {
        String corps = lue(jeton("conseillère PCI"));
        assertThat(JsonPath.<String>read(corps, "$.type.code")).isEqualTo(type);
        assertThat(JsonPath.<String>read(corps, "$.historique[0].type.code")).isEqualTo(initial);
        assertThat(JsonPath.<String>read(corps, "$.historique[1].motif")).isEqualTo(JEU.texte("/correction/motif"));
    }

    @Alors("le journal de preuve consigne {texte} pour l'usager")
    public void journalDePreuve(String nature) {
        assertThat(ContexteBdd.base().sql("SELECT nature FROM audit.consultation_sensible WHERE locataire_id = ? AND patient_id = ?")
                .params(monde.locataire(), patient).query(String.class).list()).containsExactly(nature);
    }
}
