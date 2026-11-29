package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.Api;
import ca.vinaitsolution.vinamedic.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.bdd.socle.Profils;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.infrastructure.DonneesCliniquesEssai;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.ConsommationBoiteAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Antibioprophylaxie chirurgicale (EF-28, DV-2.27 ; VM-11) : règles de prophylaxie rédigées et approuvées par deux personnes, cas
 * chirurgical saisi, doses à l'heure près, dépistage par la boîte d'envoi, alertes et conformité d'une période. Jeu :
 * {@code prophylaxie.json}.
 */
public class EtapesAntibioprophylaxie {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("prophylaxie");
    private static final String CHIRURGIES = "/api/v1/decision/chirurgies";

    /** Ce que les étapes lisent du contexte Spring pour exécuter le dépistage du seul tenant du scénario. */
    public record Depistage(RegleRepository regles, AlerteRepository alertes, BoiteDepistage boite,
                            EvaluerUsagerGestionnaire.Depistage lectures, EvaluerUsagerGestionnaire.Services services,
                            ConsommationBoiteAdaptateur.Moyens moyens) {
    }

    private final Monde monde;
    private final Api api;
    private final Profils profils;
    private final MockMvc mvc;
    private final Depistage depistage;
    private final Map<String, DonneesCliniquesEssai.Molecule> molecules = new HashMap<>();
    private UUID patient;

    public EtapesAntibioprophylaxie(Monde monde, Api api, Profils profils, ApplicationContext contexte) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
        this.mvc = contexte.getBean(MockMvc.class);
        this.depistage = new Depistage(contexte.getBean(RegleRepository.class), contexte.getBean(AlerteRepository.class),
                contexte.getBean(BoiteDepistage.class), contexte.getBean(EvaluerUsagerGestionnaire.Depistage.class),
                contexte.getBean(EvaluerUsagerGestionnaire.Services.class), contexte.getBean(ConsommationBoiteAdaptateur.Moyens.class));
    }

    private static LocalDate aujourdhui() {
        return DonneesCliniquesEssai.AUJOURDHUI;
    }

    private DonneesCliniquesEssai donnees() {
        return new DonneesCliniquesEssai(monde.locataire());
    }

    private LocalDateTime incision() {
        return aujourdhui().minusDays(JEU.noeud("/chirurgie/joursAvantAujourdhui").asInt())
                .atTime(LocalTime.parse(JEU.texte("/chirurgie/heureIncision")));
    }

    private LocalDateTime fin() {
        return incision().plusHours(JEU.noeud("/chirurgie/dureeHeures").asInt());
    }

    @Étantdonné("l'antibioprophylaxie préparée pour le tenant")
    public void preparer() {
        DonneesCliniquesEssai donnees = donnees();
        donnees.echelle();
        List<String> types = new ArrayList<>();
        JEU.noeud("/typesChirurgie").forEach(type -> types.add(type.asString()));
        donnees.typesChirurgie(types.toArray(String[]::new));
        JEU.noeud("/molecules").forEach(molecule -> molecules.put(molecule.get("code").asString(), donnees.antimicrobien(
                molecule.get("code").asString(), molecule.get("codeAtc").asString(), aujourdhui().minusDays(60), null)));
        patient = donnees.patient();
    }

    @Étantdonné("la règle {texte} du jeu approuvée par une autre personne")
    public void regleApprouvee(String cle) {
        Monde.Reponse creation = api.envoyer(profils.jeton("pharmacienne prophylaxie"), "/api/v1/decision/regles", regle(cle));
        assertThat(creation.statut()).as(creation.corps()).isEqualTo(201);
        String id = JsonPath.read(creation.corps(), "$.id");
        Monde.Reponse approbation = avecVersion(profils.jeton("approbatrice prophylaxie"),
                "/api/v1/decision/regles/" + id + "/versions/1/approbation", "0", "");
        assertThat(approbation.statut()).as(approbation.corps()).isEqualTo(204);
    }

    @Quand("{texte} rédige la règle {texte} du jeu")
    public void rediger(String profil, String cle) {
        api.envoyer(profils.jeton(profil), "/api/v1/decision/regles", regle(cle));
    }

    private static String regle(String cle) {
        JsonNode regle = JEU.noeud("/regles/" + cle);
        return "{\"code\": \"PROPHYLAXIE-" + cle + "\", \"libelles\": {\"fr-CA\": \"Antibioprophylaxie " + cle + "\"}, "
                + "\"strategie\": \"" + regle.get("strategie").asString() + "\", \"parametres\": " + regle.get("parametres")
                + ", \"priorite\": \"" + JEU.texte("/priorite") + "\", \"effetDu\": \"" + aujourdhui() + "\", \"suggestion\": {\"fr-CA\": \"" + JEU.texte("/suggestion") + "\"}, "
                + "\"delaiRearmementJours\": 7}";
    }

    @Étantdonné("{texte} administrée à l'usager {int} minutes avant l'incision")
    public void administreeAvant(String molecule, int minutes) {
        donnees().administration(patient, molecules.get(molecule), incision().minusMinutes(minutes));
    }

    @Étantdonné("{texte} administrée à l'usager {int} minutes avant l'incision d'aujourd'hui")
    public void administreeAvantAujourdhui(String molecule, int minutes) {
        donnees().administration(patient, molecules.get(molecule), aujourdhui().atStartOfDay().minusMinutes(minutes));
    }

    @Étantdonné("{texte} administrée à l'usager {int} heures après la fin de la chirurgie")
    public void administreeApres(String molecule, int heures) {
        donnees().administration(patient, molecules.get(molecule), fin().plusHours(heures));
    }

    @Quand("{texte} saisit la chirurgie de l'usager")
    public void saisir(String profil) {
        Monde.Reponse reponse = api.envoyer(profils.jeton(profil), CHIRURGIES, cas(incision(), fin()));
        if (reponse.statut() == 201) {
            monde.retenir("chirurgie", JsonPath.read(reponse.corps(), "$.id"));
        }
    }

    @Quand("{texte} saisit une chirurgie de l'usager incisée aujourd'hui")
    public void saisirAujourdhui(String profil) {
        LocalDateTime incision = aujourdhui().atStartOfDay();
        Monde.Reponse reponse = api.envoyer(profils.jeton(profil), CHIRURGIES, cas(incision, incision.plusMinutes(30)));
        assertThat(reponse.statut()).as(reponse.corps()).isEqualTo(201);
    }

    @Quand("{texte} saisit une chirurgie de l'usager qui finit avant son incision")
    public void saisirARebours(String profil) {
        api.envoyer(profils.jeton(profil), CHIRURGIES, cas(incision(), incision().minusHours(1)));
    }

    private String cas(LocalDateTime incision, LocalDateTime fin) {
        return "{\"patientId\": \"" + patient + "\", \"typeChirurgie\": \"" + JEU.texte("/chirurgie/type") + "\", \"incisionLe\": \""
                + incision + "\", \"finLe\": \"" + fin + "\"}";
    }

    @Et("le dépistage s'exécute")
    public void depister() {
        new ConsommationBoiteAdaptateur((Pagination pagination) -> new Page<>(List.of(monde.locataire().toString()), 1, 1, 1),
                new EvaluerUsagerGestionnaire(depistage.regles(), depistage.alertes(), depistage.lectures(), depistage.services()),
                depistage.boite(), new ConsommationBoiteAdaptateur.Moyens(depistage.moyens().transaction(),
                depistage.moyens().horloge(), depistage.moyens().mesures(),
                new ProprietesDecision.Boite(true, null, 100, 5, Duration.ZERO, null))).consommer();
    }

    @Alors("une alerte de motif {texte} est ouverte pour l'usager")
    public void alerteOuverte(String motif) {
        Monde.Reponse reponse = alertes();
        assertThat(JsonPath.<List<String>>read(reponse.corps(), "$.elements[*].motif.code")).as(reponse.corps()).containsExactly(motif);
    }

    @Alors("aucune alerte n'est ouverte pour l'usager")
    public void aucuneAlerte() {
        Monde.Reponse reponse = alertes();
        assertThat(JsonPath.<Integer>read(reponse.corps(), "$.total")).as(reponse.corps()).isZero();
    }

    private Monde.Reponse alertes() {
        Monde.Reponse reponse = api.lire(profils.jeton("pharmacienne prophylaxie"), "/api/v1/decision/alertes?patientId=" + patient);
        assertThat(reponse.statut()).as(reponse.corps()).isEqualTo(200);
        return reponse;
    }

    @Quand("{texte} consulte la conformité des {int} derniers jours")
    public void consulterConformite(String profil, int jours) {
        LocalDate aujourdhui = aujourdhui();
        api.lire(profils.jeton(profil), "/api/v1/decision/antibioprophylaxie/conformite?du=" + aujourdhui.minusDays(jours) + "&au="
                + aujourdhui);
    }

    @Et("la règle {texte} compte {int} chirurgie non conforme sur {int} jugée")
    public void conformiteDeLaRegle(String cle, int nonConformes, int jugees) {
        String corps = monde.derniere().corps();
        String filtre = "$.regles[?(@.regle.code == 'PROPHYLAXIE-" + cle + "')]";
        assertThat(JsonPath.<List<Integer>>read(corps, filtre + ".nonConformes")).as(corps).containsExactly(nonConformes);
        assertThat(JsonPath.<List<Integer>>read(corps, filtre + ".jugees")).containsExactly(jugees);
    }

    @Quand("{texte} d'un autre tenant consulte le cas chirurgical")
    public void consulterAilleurs(String profil) {
        api.lire(profils.jetonAilleurs(profil, UUID.randomUUID()), CHIRURGIES + "/${chirurgie}");
    }

    @Quand("{texte} annule le cas chirurgical sur la version {texte}")
    public void annuler(String profil, String version) {
        avecVersion(profils.jeton(profil), monde.remplir(CHIRURGIES + "/${chirurgie}/annulation"), version,
                "{\"motif\": \"" + JEU.texte("/motifAnnulation") + "\"}");
    }

    /** Écriture sur une version lue ({@code If-Match}, ADR 0040) ; la réponse est retenue par le monde du scénario. */
    private Monde.Reponse avecVersion(String jeton, String chemin, String version, String corps) {
        try {
            var resultat = mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).header(HttpHeaders.IF_MATCH,
                    "\"" + version + "\"").contentType(MediaType.APPLICATION_JSON).content(corps)).andReturn().getResponse();
            Monde.Reponse reponse = new Monde.Reponse(resultat.getStatus(), resultat.getContentAsString(StandardCharsets.UTF_8),
                    String.valueOf(resultat.getContentType()), "");
            monde.repondu(reponse);
            return reponse;
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }
}
