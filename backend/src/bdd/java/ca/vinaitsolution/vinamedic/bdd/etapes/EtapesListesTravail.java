package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.Api;
import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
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
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Listes de travail et suivi des usagers (VM-09 ; EF-09, EF-17 ; DV-2.8, DV-2.16). Jeu : {@code listes-travail.json}. Les usagers
 * fictifs sont admis directement dans {@code parcours} (connexion du propriétaire) ; tout le reste passe par l'API réelle.
 */
public class EtapesListesTravail {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("listes-travail");
    private static final String LISTES = "/api/v1/listes-travail";
    private final Monde monde;
    private final Api api;
    private final MockMvc mvc;

    public EtapesListesTravail(Monde monde, Api api, MockMvc mvc) {
        this.monde = monde;
        this.api = api;
        this.mvc = mvc;
    }

    @Étantdonné("les usagers du jeu admis et en cours de séjour")
    public void lesUsagersEnCours() {
        JEU.noeud("/usagers").properties().forEach(entree -> admettre(entree.getKey(), entree.getValue()));
    }

    @Étantdonné("{texte} crée la liste {texte} du jeu")
    public void creerLaListe(String profil, String liste) {
        String corps = api.envoyer(jeton(profil), LISTES, JEU.json("/listes/" + liste)).corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(201);
        monde.retenir("liste " + liste, JsonPath.read(corps, "$.id"));
    }

    @Quand("{texte} consulte la liste {texte}")
    public void consulter(String profil, String liste) {
        api.lire(jeton(profil), LISTES + "/${liste " + liste + "}/usagers");
    }

    @Quand("{texte} consulte la liste {texte} triée par {texte}")
    public void consulterTriee(String profil, String liste, String tri) {
        api.lire(jeton(profil), LISTES + "/${liste " + liste + "}/usagers?tri=" + tri + "&ordre=" + JEU.texte("/tris/" + tri + "/ordre"));
    }

    @Quand("{texte} consulte la liste {texte} en alerte seulement")
    public void consulterEnAlerte(String profil, String liste) {
        api.lire(jeton(profil), LISTES + "/${liste " + liste + "}/usagers?enAlerte=true");
    }

    @Quand("{texte} consulte la liste {texte} du motif {texte}")
    public void consulterDuMotif(String profil, String liste, String motif) {
        api.lire(jeton(profil), LISTES + "/${liste " + liste + "}/usagers?motif=" + motif);
    }

    @Quand("{texte} consulte la liste {texte} filtrée par {texte} du jeu")
    public void consulterFiltree(String profil, String liste, String filtres) {
        api.lire(jeton(profil), LISTES + "/${liste " + liste + "}/usagers?" + JEU.texte("/filtres/" + filtres));
    }

    @Quand("{texte} lit les valeurs des filtres de la liste {texte}")
    public void lireLesValeursDesFiltres(String profil, String liste) {
        api.lire(jeton(profil), LISTES + "/${liste " + liste + "}/valeurs-filtres");
    }

    @Quand("{texte} d'un autre tenant lit les valeurs des filtres de la liste {texte}")
    public void lireLesValeursDesFiltresDAilleurs(String profil, String liste) {
        UUID autreTenant = UUID.randomUUID();
        Jetons.inscrire(autreTenant);
        api.lire(Jetons.porteur(autreTenant, permissions(profil)), LISTES + "/${liste " + liste + "}/valeurs-filtres");
    }

    @Quand("{texte} retire {texte} de la liste {texte}")
    public void retirer(String profil, String usager, String liste) {
        api.envoyer(jeton(profil), LISTES + "/${liste " + liste + "}/usagers", "{\"patientId\":\"${" + usager + "}\",\"estRetire\":true}");
    }

    @Quand("{texte} ajoute {texte} à la liste {texte} avec l'annotation {texte} du jeu")
    public void ajouter(String profil, String usager, String liste, String annotation) {
        api.envoyer(jeton(profil), LISTES + "/${liste " + liste + "}/usagers", "{\"patientId\":\"${" + usager + "}\",\"annotation\":\""
                + JEU.texte("/annotations/" + annotation) + "\"}");
    }

    @Quand("{texte} annote {texte} de la liste {texte} sur sa première version avec l'annotation {texte} du jeu")
    public void annoter(String profil, String usager, String liste, String annotation) {
        remplacer(jeton(profil), LISTES + "/${liste " + liste + "}/usagers/${" + usager + "}", "\"0\"",
                "{\"annotation\":\"" + JEU.texte("/annotations/" + annotation) + "\",\"estRetire\":false}");
    }

    @Quand("{texte} exporte la liste {texte} vers Excel")
    public void exporter(String profil, String liste) {
        api.lire(jeton(profil), LISTES + "/${liste " + liste + "}/export?format=xlsx");
    }

    @Étantdonné("une alerte ouverte de rang {int} pour {texte}")
    public void uneAlerte(int rang, String usager) {
        UUID regle = UUID.randomUUID();
        ContexteBdd.base().sql("INSERT INTO decision.regle (locataire_id, id, code, libelle_fr, version, modifie_par, modifie_le) "
                        + "VALUES (?, ?, ?, 'Durée de traitement', 0, 'bdd', now())")
                .params(monde.locataire(), regle, "R" + rang + "-" + regle.toString().substring(0, 4).toUpperCase(java.util.Locale.ROOT))
                .update();
        ContexteBdd.base().sql("INSERT INTO decision.alerte (locataire_id, id, patient_id, regle_id, version_regle, strategie, nature, "
                        + "priorite_code, priorite_rang, etat, motif_code, motif_arguments, suggestion_fr, nouvelle_du, emise_le, constate_le, "
                        + "modifie_le) VALUES (?, ?, ?, ?, 1, 'DUREE_DEPASSEE', 'ALERTE', ?, ?, 'NOUVELLE', 'decision.motif.duree-depassee', "
                        + "'{}'::jsonb, 'Réévaluer', current_date, now(), now(), now())")
                .params(monde.locataire(), UUID.randomUUID(), UUID.fromString(monde.identifiant(usager)), regle, "P" + rang, rang).update();
    }

    @Quand("{texte} prend en charge le suivi de {texte}")
    public void prendreEnCharge(String profil, String usager) {
        api.envoyer(jeton(profil), "/api/v1/patients/${" + usager + "}/suivi", "{}");
    }

    @Quand("{texte} transfère le suivi de {texte} à {texte} sur la version {int}")
    public void transferer(String profil, String usager, String destinataire, int version) {
        remplacer(jeton(profil), "/api/v1/patients/${" + usager + "}/suivi", "\"" + version + "\"",
                "{\"destinataireId\":\"" + compte(destinataire) + "\"}");
    }

    @Quand("{texte} consulte le suivi de {texte}")
    public void consulterLeSuivi(String profil, String usager) {
        api.lire(jeton(profil), "/api/v1/patients/${" + usager + "}/suivi");
    }

    @Quand("{texte} limitée à {texte} consulte la liste {texte}")
    public void consulterLimitee(String profil, String installation, String liste) {
        api.lire(jetonLimite(profil, installation), LISTES + "/${liste " + liste + "}/usagers");
    }

    @Quand("{texte} limitée à {texte} prend en charge le suivi de {texte}")
    public void prendreEnChargeLimitee(String profil, String installation, String usager) {
        api.envoyer(jetonLimite(profil, installation), "/api/v1/patients/${" + usager + "}/suivi", "{}");
    }

    private String jetonLimite(String profil, String installation) {
        return Jetons.porteurLimite(monde.locataire(), UUID.fromString(monde.identifiant(installation)), permissions(profil));
    }

    @Quand("{texte} d'un autre tenant consulte la liste {texte}")
    public void consulterDAilleurs(String profil, String liste) {
        api.lire(Jetons.porteur(UUID.randomUUID(), permissions(profil)), LISTES + "/${liste " + liste + "}/usagers");
    }

    @Alors("la liste présente, dans l'ordre, {texte}")
    public void laListePresente(String usagers) {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        List<String> attendus = List.of(usagers.split(", ")).stream().map(monde::identifiant).toList();
        List<String> lus = JsonPath.read(monde.derniere().corps(), "$.elements[*].patientId");
        assertThat(lus).containsExactlyElementsOf(attendus);
    }

    @Alors("la liste compte {int} usagers, {texte} en premier")
    public void laListeCompte(int nombre, String premier) {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        assertThat((Integer) JsonPath.read(monde.derniere().corps(), "$.total")).isEqualTo(nombre);
        assertThat((String) JsonPath.read(monde.derniere().corps(), "$.elements[0].patientId")).isEqualTo(monde.identifiant(premier));
    }

    @Alors("le premier usager est celui que le jeu attend pour le tri {texte}")
    public void lePremierUsager(String tri) {
        assertThat(monde.derniere().statut()).isEqualTo(200);
        String premier = JsonPath.read(monde.derniere().corps(), "$.elements[0].patientId");
        assertThat(premier).isEqualTo(monde.identifiant(JEU.texte("/tris/" + tri + "/premier")));
    }

    @Et("{texte} est en alerte de priorité de rang {int}, avec sa localisation, sa durée, son service et son motif")
    public void enAlerte(String usager, int rang) {
        String chemin = "$.elements[?(@.patientId == '" + monde.identifiant(usager) + "')]";
        String corps = monde.derniere().corps();
        assertThat(JsonPath.<List<Integer>>read(corps, chemin + ".alertes.prioriteRang")).containsExactly(rang);
        assertThat(JsonPath.<List<String>>read(corps, chemin + ".sejour.uniteId")).containsExactly(monde.identifiant("unité HULL MED"));
        assertThat(JsonPath.<List<Integer>>read(corps, chemin + ".sejour.dureeJours")).singleElement().satisfies(duree ->
                assertThat(duree).isNotNegative());
        assertThat(JsonPath.<List<String>>read(corps, chemin + ".sejour.specialite.code")).isNotEmpty();
        assertThat(JsonPath.<List<String>>read(corps, chemin + ".sejour.motif.code")).isNotEmpty();
    }

    @Et("l'annotation {texte} du jeu accompagne {texte}")
    public void annotationPresente(String annotation, String usager) {
        List<String> lues = JsonPath.read(monde.derniere().corps(), "$.elements[?(@.patientId == '" + monde.identifiant(usager)
                + "')].entree.annotation");
        assertThat(lues).containsExactly(JEU.texte("/annotations/" + annotation));
    }

    @Alors("le fichier reçu est un classeur Excel nommé d'après la liste")
    public void unClasseurExcel() {
        assertThat(monde.derniere().statut()).isEqualTo(200);
        assertThat(monde.derniere().typeContenu()).contains("spreadsheetml");
        assertThat(monde.derniere().disposition()).contains("liste-de-travail-").contains(".xlsx");
    }

    @Alors("le suivi de {texte} est confié à {texte}")
    public void suiviConfie(String usager, String destinataire) {
        api.lire(jeton(destinataire), "/api/v1/patients/${" + usager + "}/suivi");
        assertThat(monde.derniere().statut()).isEqualTo(200);
        assertThat((Boolean) JsonPath.read(monde.derniere().corps(), "$.estMoi")).isTrue();
    }

    @Et("le journal chaîné consigne {int} changement(s) de responsable du suivi de {texte}")
    public void leJournalConsigne(int nombre, String usager) {
        List<String> objets = ContexteBdd.base().sql("SELECT objet FROM audit.entree_journal_configuration WHERE locataire_id = ? "
                + "AND domaine = 'suivi.suivi.transferer'").params(monde.locataire()).query(String.class).list();
        assertThat(objets).hasSize(nombre).containsOnly(monde.identifiant(usager));
    }

    private void admettre(String nom, JsonNode usager) {
        UUID patient = UUID.randomUUID();
        UUID sejour = UUID.randomUUID();
        UUID unite = UUID.fromString(monde.identifiant(usager.get("unite").asString()));
        UUID installation = ContexteBdd.base().sql("SELECT installation_id FROM organisation.unite WHERE locataire_id = ? AND id = ?")
                .params(monde.locataire(), unite).query(UUID.class).single();
        LocalDateTime admission = LocalDateTime.parse(usager.get("admission").asString());
        ContexteBdd.base().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Fictif', ?, 'FICTIF', DATE '1950-01-01', 'PROVISOIRE')").params(monde.locataire(), patient, nom).update();
        String medecin = usager.get("medecin").asString();
        ContexteBdd.base().sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, "
                        + "medecin_systeme, medecin_code, medecin_nom, specialite_systeme, specialite_code, raison_systeme, raison_code, "
                        + "sexe_systeme, sexe_code, age_admission) VALUES (?, ?, ?, ?, ?, ?, 'ADT', ?, ?, 'ADT', ?, 'ADT', ?, 'ADT', ?, ?)")
                .params(monde.locataire(), sejour, patient, installation, "V-" + sejour.toString().substring(0, 8), admission, medecin,
                        "Dr " + medecin, usager.get("specialite").asString(), usager.get("motif").asString(), usager.get("sexe").asString(),
                        usager.get("age").asInt()).update();
        ContexteBdd.base().sql("INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature) "
                + "VALUES (?, ?, 0, ?, ?, 'ADMISSION')").params(monde.locataire(), sejour, unite, admission).update();
        monde.retenir(nom, patient.toString());
    }

    private void remplacer(String jeton, String chemin, String version, String corps) {
        MockHttpServletRequestBuilder requete = put(monde.remplir(chemin)).header(HttpHeaders.AUTHORIZATION, jeton)
                .header(HttpHeaders.IF_MATCH, version).contentType(MediaType.APPLICATION_JSON).content(monde.remplir(corps));
        try {
            var resultat = mvc.perform(requete).andReturn().getResponse();
            monde.repondu(new Monde.Reponse(resultat.getStatus(), resultat.getContentAsString(StandardCharsets.UTF_8),
                    String.valueOf(resultat.getContentType()), String.valueOf(resultat.getHeader(HttpHeaders.CONTENT_DISPOSITION))));
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }

    /** Identifiant du compte de ce profil dans le tenant du scénario (créé par son jeton). */
    private String compte(String profil) {
        jeton(profil);
        return ContexteBdd.base().sql("SELECT id::text FROM identite.utilisateur WHERE locataire_id = ? AND sujet = ?")
                .params(monde.locataire(), Jetons.sujet(permissions(profil))).query(String.class).single();
    }

    private String jeton(String profil) {
        return Jetons.porteur(monde.locataire(), permissions(profil));
    }

    private static String[] permissions(String profil) {
        List<String> permissions = new ArrayList<>();
        JEU.noeud("/profils/" + profil.replace("~", "~0").replace("/", "~1")).forEach(permission -> permissions.add(permission.asString()));
        return permissions.toArray(String[]::new);
    }
}
