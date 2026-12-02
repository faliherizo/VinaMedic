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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Rapports (VM-15 : EF-04, EF-05, EF-06, EF-07). Jeu : {@code rapports.json}. Les interventions et les rapports passent par l'API
 * réelle ; seuls les catalogues, les usagers et les alertes (émises par le moteur de dépistage, hors de cette story) sont posés
 * directement.
 */
public class EtapesRapports {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("rapports");
    private static final String RAPPORT = "/api/v1/rapport";
    private static final String MODELES = RAPPORT + "/modeles";
    private final Monde monde;
    private final MockMvc mvc;
    private final RegleRepository regles;
    private final AlerteRepository alertes;

    public EtapesRapports(Monde monde, MockMvc mvc, RegleRepository regles, AlerteRepository alertes) {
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

    /** Statut, corps, type de contenu et {@code Content-Disposition} (pièce jointe d'un export) ou {@code ETag}. */
    private Monde.Reponse executer(MockHttpServletRequestBuilder requete, String jeton) {
        try {
            var resultat = mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton)).andReturn().getResponse();
            String disposition = resultat.getHeader(HttpHeaders.CONTENT_DISPOSITION);
            Monde.Reponse reponse = new Monde.Reponse(resultat.getStatus(), resultat.getContentAsString(StandardCharsets.UTF_8),
                    String.valueOf(resultat.getContentType()), String.valueOf(disposition == null ? resultat.getHeader(HttpHeaders.ETAG)
                    : disposition));
            monde.repondu(reponse);
            return reponse;
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }

    private Monde.Reponse envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) {
        return executer(requete.contentType(MediaType.APPLICATION_JSON).content(corps), jeton);
    }

    private void consigner(String type, String resultat) {
        UUID patient = UUID.randomUUID();
        new DonneesInterventionEssai(ContexteBdd.base(), monde.locataire()).usager(patient);
        Monde.Reponse reponse = envoyer(post("/api/v1/intervention/interventions"), jeton("pharmacienne ATB"),
                JsonNodeFactory.instance.objectNode().put("patientId", patient.toString()).put("type", type)
                        .put("recommandation", JEU.texte("/intervention/recommandation")).toString());
        assertThat(reponse.statut()).as(reponse.corps()).isEqualTo(201);
        if (resultat.isEmpty()) {
            return;
        }
        ObjectNode suivi = JsonNodeFactory.instance.objectNode().put("date", LocalDate.now(ZoneId.of("America/Toronto")).toString())
                .put("commentaire", JEU.texte("/intervention/commentaire")).put("resultat", resultat);
        Monde.Reponse suivie = executer(post("/api/v1/intervention/interventions/" + JsonPath.read(reponse.corps(), "$.id") + "/suivis")
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON).content(suivi.toString()),
                jeton("pharmacienne ATB"));
        assertThat(suivie.statut()).as(suivie.corps()).isIn(200, 201, 204);
    }

    @Étantdonné("les catalogues d'intervention de l'organisme")
    public void lesCatalogues() {
        Jetons.inscrire(monde.locataire());
        new DonneesInterventionEssai(ContexteBdd.base(), monde.locataire()).catalogues();
    }

    @Et("cette semaine, deux désescalades dont une acceptée, et un arrêt refusé")
    public void troisInterventions() {
        consigner("DESESCALADE", "ACCEPTEE");
        consigner("DESESCALADE", "");
        consigner("ARRET", "REFUSEE");
    }

    @Étantdonné("en juin 2026, deux alertes de la règle {texte} et une de la règle {texte}")
    public void troisAlertes(String premiere, String seconde) {
        LocataireId locataire = new LocataireId(monde.locataire());
        RegleDepistage duree = DecisionFabrique.approuvee(locataire, premiere, DecisionFabrique.dureeMax(7, DecisionFabrique.AUJOURDHUI));
        RegleDepistage dose = DecisionFabrique.approuvee(locataire, seconde, DecisionFabrique.dureeMax(7, DecisionFabrique.AUJOURDHUI));
        regles.ajouter(duree);
        regles.ajouter(dose);
        alertes.ajouter(DecisionFabrique.alerte(locataire, new PatientRef(UUID.randomUUID()), duree.id()));
        alertes.ajouter(DecisionFabrique.alerte(locataire, new PatientRef(UUID.randomUUID()), duree.id()));
        Alerte autre = DecisionFabrique.alerte(locataire, new PatientRef(UUID.randomUUID()), dose.id());
        alertes.ajouter(autre);
    }

    @Quand("{texte} consulte le catalogue des rapports")
    public void consulterLesTypes(String profil) {
        executer(get(RAPPORT + "/types"), jeton(profil));
    }

    @Quand("{texte} produit le rapport {texte}")
    public void produire(String profil, String rapport) {
        envoyer(post(RAPPORT + "/executions"), jeton(profil), JEU.json("/rapports/" + rapport));
    }

    @Quand("{texte} exporte le rapport {texte} en {texte}")
    public void exporter(String profil, String rapport, String format) {
        envoyer(post(RAPPORT + "/exports").param("format", format), jeton(profil), JEU.json("/rapports/" + rapport));
    }

    @Quand("{texte} enregistre le rapport préconfiguré du jeu")
    public void creerModele(String profil) {
        Monde.Reponse reponse = envoyer(post(MODELES), jeton(profil), JEU.json("/modele"));
        if (reponse.statut() == 201) {
            String chemin = JsonPath.<List<String>>read(executerSansRetenir(jeton(profil)), "$[?(@.code == '" + JEU.texte("/modele/code")
                    + "')].id").getFirst();
            monde.retenir("modele", chemin);
        }
    }

    private String executerSansRetenir(String jeton) {
        try {
            return mvc.perform(get(MODELES).header(HttpHeaders.AUTHORIZATION, jeton)).andReturn().getResponse()
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }

    @Étantdonné("le rapport préconfiguré du jeu, enregistré par la superutilisatrice")
    public void leModeleEnregistre() {
        creerModele("superutilisatrice");
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(201);
    }

    @Quand("{texte} exécute le rapport préconfiguré")
    public void executerModele(String profil) {
        executer(get(MODELES + "/" + monde.identifiant("modele") + "/execution"), jeton(profil));
    }

    @Quand("{texte} revoit le rapport préconfiguré sur la version {texte}")
    public void revoirModele(String profil, String version) {
        envoyer(put(MODELES + "/" + monde.identifiant("modele")).header(HttpHeaders.IF_MATCH, "\"" + version + "\""), jeton(profil),
                JEU.json("/modeleRevu"));
    }

    @Quand("un autre organisme exécute le rapport préconfiguré")
    public void unAutreOrganismeExecute() {
        executer(get(MODELES + "/" + monde.identifiant("modele") + "/execution"),
                Jetons.porteur(UUID.randomUUID(), "rapport.executer"));
    }

    @Quand("{texte} consulte les valeurs proposées au filtre {texte}")
    public void consulterLesValeurs(String profil, String filtre) {
        executer(get(RAPPORT + "/filtres/" + filtre + "/valeurs"), jeton(profil));
    }

    @Quand("{texte} exporte le rapport préconfiguré en {texte}")
    public void exporterModele(String profil, String format) {
        executer(get(MODELES + "/" + monde.identifiant("modele") + "/export").param("format", format), jeton(profil));
    }

    @Quand("un autre organisme exporte le rapport préconfiguré en {texte}")
    public void unAutreOrganismeExporte(String format) {
        executer(get(MODELES + "/" + monde.identifiant("modele") + "/export").param("format", format),
                Jetons.porteur(UUID.randomUUID(), "rapport.executer"));
    }

    @Alors("le rapport compte la ligne {texte}")
    public void leRapportCompteLaLigne(String ligne) {
        List<String> lignes = JsonPath.<List<List<String>>>read(monde.derniere().corps(), "$.lignes").stream()
                .map(cellules -> String.join(" | ", cellules)).toList();
        assertThat(lignes).contains(ligne);
    }

    @Alors("le fichier exporté est une pièce jointe {texte} de type {texte}")
    public void leFichierExporte(String extension, String type) {
        assertThat(monde.derniere().disposition()).startsWith("attachment").contains("." + extension + "\"");
        assertThat(monde.derniere().typeContenu()).contains(type);
    }

    @Et("le fichier exporté contient {texte}")
    public void leFichierContient(String texte) {
        assertThat(monde.derniere().corps()).contains(texte);
    }
}
