package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Notes évolutives (VM-13 : EF-14, EF-15, EF-16 ; EF-03, EF-34). Jeu : {@code notes.json}. Les écritures passent par l'API réelle
 * (If-Match, ressaisie du mot de passe) ; seuls le paramétrage (catalogues, usager, compte local, plage interne) et l'altération
 * « hors de VinaMedic » sont posés directement en base.
 */
public class EtapesNotes {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("notes");
    private static final String MODELES = "/api/v1/intervention/modeles-notes";
    private static final String NOTES = "/api/v1/intervention/notes";
    private static final String DEPOTS = "/api/v1/intervention/depots";
    private final Monde monde;
    private final MockMvc mvc;
    private final HachageMotDePasse hachage;
    private final UUID patient = UUID.randomUUID();

    public EtapesNotes(Monde monde, MockMvc mvc, HachageMotDePasse hachage) {
        this.monde = monde;
        this.mvc = mvc;
        this.hachage = hachage;
    }

    private static String[] permissions(String profil) {
        List<String> permissions = new ArrayList<>();
        JEU.noeud("/profils/" + profil).forEach(permission -> permissions.add(permission.asString()));
        return permissions.toArray(String[]::new);
    }

    private String jeton(String profil) {
        return Jetons.porteur(monde.locataire(), permissions(profil));
    }

    private Monde.Reponse executer(MockHttpServletRequestBuilder requete, String jeton, String version) {
        Monde.Reponse reponse = executerSansRetenir(requete, jeton, version);
        monde.repondu(reponse);
        return reponse;
    }

    /** Requête de préparation ou de lecture interne : sa réponse ne devient pas la « dernière réponse » du scénario. */
    private Monde.Reponse executerSansRetenir(MockHttpServletRequestBuilder requete, String jeton, String version) {
        try {
            MockHttpServletRequestBuilder avecJeton = requete.header(HttpHeaders.AUTHORIZATION, jeton);
            var resultat = mvc.perform(version == null ? avecJeton : avecJeton.header(HttpHeaders.IF_MATCH, version)).andReturn()
                    .getResponse();
            return new Monde.Reponse(resultat.getStatus(), resultat.getContentAsString(StandardCharsets.UTF_8),
                    String.valueOf(resultat.getContentType()), String.valueOf(resultat.getHeader(HttpHeaders.ETAG)));
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }

    private Monde.Reponse envoyer(MockHttpServletRequestBuilder requete, String jeton, String version, ObjectNode corps) {
        return executer(requete.contentType(MediaType.APPLICATION_JSON).content(corps.toString()), jeton, version);
    }

    private ObjectNode modele(String corps, boolean estActif) {
        ObjectNode modele = JsonNodeFactory.instance.objectNode().put("code", JEU.texte("/modele/code"))
                .put("typeDocument", JEU.texte("/modele/typeDocument")).put("corps", corps).put("estActif", estActif);
        modele.putObject("libelles").put("fr-CA", JEU.texte("/modele/libelle"));
        return modele;
    }

    /** Identifiant du modèle créé, relu dans la liste par son code. */
    private String modeleCree(Monde.Reponse reponse) {
        assertThat(reponse.statut()).as(reponse.corps()).isEqualTo(201);
        String modeles = executerSansRetenir(get(MODELES), jeton("pharmacienne ATB"), null).corps();
        return JsonPath.<List<String>>read(modeles, "$[?(@.code == '" + JEU.texte("/modele/code") + "')].id").getFirst();
    }

    private String versionCourante() {
        return "\"" + JsonPath.<Integer>read(executerSansRetenir(get(NOTES + "/" + monde.identifiant("note")), jeton("conseillère PCI"), null)
                .corps(), "$.version") + "\"";
    }

    private String verification() {
        return executerSansRetenir(get(NOTES + "/" + monde.identifiant("note") + "/verification"), jeton("conseillère PCI"), null).corps();
    }

    private List<String> natures() {
        return ContexteBdd.base().sql("SELECT nature FROM audit.consultation_sensible WHERE locataire_id = ? AND element_id = ?::uuid")
                .params(monde.locataire(), monde.identifiant("note")).query(String.class).list();
    }

    @Étantdonné("une intervention consignée pour un usager, avec les types de document désignés par l'organisme")
    public void uneInterventionConsignee() {
        Jetons.inscrire(monde.locataire());
        DonneesInterventionEssai donnees = new DonneesInterventionEssai(ContexteBdd.base(), monde.locataire());
        donnees.catalogues();
        donnees.typesDocuments();
        donnees.usager(patient);
        ObjectNode intervention = JsonNodeFactory.instance.objectNode().put("patientId", patient.toString())
                .put("type", JEU.texte("/intervention/type")).put("recommandation", JEU.texte("/intervention/recommandation"));
        Monde.Reponse reponse = envoyer(post("/api/v1/intervention/interventions"), jeton("pharmacienne ATB"), null, intervention);
        assertThat(reponse.statut()).as(reponse.corps()).isEqualTo(201);
        monde.retenir("intervention", JsonPath.read(reponse.corps(), "$.id"));
    }

    /** Types de document seuls, pour un scénario dont l'intervention vient d'une alerte (programme de bout en bout, VM-24). */
    @Et("les types de document désignés par l'organisme")
    public void lesTypesDeDocument() {
        new DonneesInterventionEssai(ContexteBdd.base(), monde.locataire()).typesDocuments();
    }

    @Et("{texte} a un compte local et travaille depuis le réseau de l'organisme")
    public void unCompteLocal(String profil) {
        String sujet = Jetons.sujet(permissions(profil));
        var base = ContexteBdd.base();
        base.sql("INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, verrouillage_minutes, "
                + "validite_lien_minutes, longueur_minimale) VALUES (?, true, 5, 15, 15, 8)").params(monde.locataire()).update();
        base.sql("INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe) "
                + "VALUES (?, md5(? || ?)::uuid, 'pharmacienne@cisss.qc.ca', ?)").params(monde.locataire(), monde.locataire().toString(), sujet,
                hachage.hacher(new MotDePasse(JEU.texte("/signature/motDePasse"))).valeur()).update();
        base.sql("INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES (?, ?, '127.0.0.0/8', 'Réseau local')")
                .params(monde.locataire(), UUID.randomUUID()).update();
    }

    @Étantdonné("l'organisme dépose ses notes signées par {texte}")
    public void laStrategieDeDepot(String strategie) {
        choisirLaStrategie("pilote des interfaces", strategie);
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(204);
    }

    @Quand("{texte} choisit la stratégie de dépôt {texte}")
    public void choisirLaStrategie(String profil, String strategie) {
        envoyer(put("/api/v1/intervention/parametres-notes/depot"), jeton(profil), null,
                JsonNodeFactory.instance.objectNode().put("strategie", strategie));
    }

    @Quand("{texte} choisit la stratégie de signature {texte}")
    public void choisirLaSignature(String profil, String strategie) {
        envoyer(put("/api/v1/intervention/parametres-notes/signature"), jeton(profil), null,
                JsonNodeFactory.instance.objectNode().put("strategie", strategie));
    }

    @Et("la signature de la note est scellée par {texte}")
    public void scellePar(String algorithme) {
        assertThat(JsonPath.<String>read(verification(), "$.signature.algorithme")).isEqualTo(algorithme);
    }

    @Quand("{texte} consulte les dépôts en attente")
    public void consulterLesDepots(String profil) {
        executer(get(DEPOTS + "?statut=EN_ATTENTE"), jeton(profil), null);
        if (monde.derniere().statut() == 200 && !JsonPath.<List<Object>>read(monde.derniere().corps(), "$.elements").isEmpty()) {
            monde.retenir("depot", JsonPath.read(monde.derniere().corps(), "$.elements[0].id"));
        }
    }

    @Quand("{texte} récupère le document du dépôt")
    public void recupererLeDocument(String profil) {
        executer(get(DEPOTS + "/" + monde.identifiant("depot") + "/document"), jeton(profil), null);
    }

    @Quand("{texte} accuse la récupération du dépôt")
    public void accuserLaRecuperation(String profil) {
        executer(post(DEPOTS + "/" + monde.identifiant("depot") + "/accuse"), jeton(profil), null);
    }

    @Quand("{texte} consulte les types de document proposés aux modèles")
    public void consulterLesTypesDeDocument(String profil) {
        executer(get("/api/v1/intervention/types-documents"), jeton(profil), null);
    }

    @Quand("{texte} crée le modèle de note du jeu")
    public void creerModele(String profil) {
        envoyer(post(MODELES), jeton(profil), null, modele(JEU.texte("/modele/corps"), true));
    }

    @Quand("{texte} crée un modèle de note dont le corps cite une variable inconnue")
    public void creerModeleInvalide(String profil) {
        envoyer(post(MODELES), jeton(profil), null, modele(JEU.texte("/modele/corpsInvalide"), true));
    }

    @Étantdonné("le modèle de note du jeu")
    public void leModele() {
        monde.retenir("modele", modeleCree(envoyer(post(MODELES), jeton("pharmacienne ATB"), null,
                modele(JEU.texte("/modele/corps"), true))));
    }

    @Étantdonné("le modèle de note du jeu, désactivé")
    public void leModeleDesactive() {
        monde.retenir("modele", modeleCree(envoyer(post(MODELES), jeton("pharmacienne ATB"), null,
                modele(JEU.texte("/modele/corps"), false))));
    }

    @Et("le modèle {texte} est listé")
    public void modeleListe(String code) {
        assertThat(JsonPath.<List<String>>read(executerSansRetenir(get(MODELES), jeton("conseillère PCI"), null).corps(), "$[*].code"))
                .containsExactly(code);
    }

    @Quand("{texte} génère une note du modèle pour l'intervention")
    public void generer(String profil) {
        Monde.Reponse reponse = envoyer(post("/api/v1/intervention/interventions/" + monde.identifiant("intervention") + "/notes"),
                jeton(profil), null, JsonNodeFactory.instance.objectNode().put("modeleId", monde.identifiant("modele")));
        if (reponse.statut() == 201) {
            monde.retenir("note", JsonPath.<String>read(executerSansRetenir(get("/api/v1/intervention/interventions/"
                    + monde.identifiant("intervention") + "/notes"), jeton("conseillère PCI"), null).corps(), "$[0].id"));
        }
    }

    @Étantdonné("une note générée du modèle")
    public void uneNoteGeneree() {
        leModele();
        generer("pharmacienne ATB");
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(201);
    }

    @Étantdonné("une note générée du modèle, signée")
    public void uneNoteSignee() {
        uneNoteGeneree();
        signer("pharmacienne ATB");
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(204);
    }

    @Et("la note contient la recommandation de l'intervention et la suggestion du modèle")
    public void contenuGenere() {
        String contenu = JsonPath.read(executerSansRetenir(get(NOTES + "/" + monde.identifiant("note")), jeton("conseillère PCI"), null).corps(),
                "$.versions[0].contenu");
        assertThat(contenu).contains(JEU.texte("/intervention/recommandation"), "réévaluer le spectre").doesNotContain("{{");
    }

    @Quand("{texte} modifie la note sur la version lue")
    public void modifier(String profil) {
        envoyer(put(NOTES + "/" + monde.identifiant("note")), jeton(profil), versionCourante(),
                JsonNodeFactory.instance.objectNode().put("contenu", JEU.texte("/note/contenuRevu")));
    }

    @Quand("{texte} modifie la note sur la version initiale")
    public void modifierSurInitiale(String profil) {
        envoyer(put(NOTES + "/" + monde.identifiant("note")), jeton(profil), "\"0\"",
                JsonNodeFactory.instance.objectNode().put("contenu", JEU.texte("/note/contenuFalsifie")));
    }

    @Et("la note compte {int} versions et est {texte}")
    public void versionsEtEtat(int versions, String etat) {
        String corps = executerSansRetenir(get(NOTES + "/" + monde.identifiant("note")), jeton("conseillère PCI"), null).corps();
        assertThat(JsonPath.<List<Object>>read(corps, "$.versions")).hasSize(versions);
        assertThat(JsonPath.<String>read(corps, "$.etat")).isEqualTo(etat);
    }

    @Quand("{texte} signe la note avec son mot de passe")
    public void signer(String profil) {
        envoyer(post(NOTES + "/" + monde.identifiant("note") + "/signature"), jeton(profil), versionCourante(),
                JsonNodeFactory.instance.objectNode().put("motDePasse", JEU.texte("/signature/motDePasse")));
    }

    @Quand("{texte} signe la note avec un mot de passe faux")
    public void signerFaux(String profil) {
        envoyer(post(NOTES + "/" + monde.identifiant("note") + "/signature"), jeton(profil), versionCourante(),
                JsonNodeFactory.instance.objectNode().put("motDePasse", JEU.texte("/signature/motDePasseFaux")));
    }

    @Et("la vérification de la note est {texte}, signée à la version {int}")
    public void verificationSignee(String statut, int version) {
        String corps = verification();
        assertThat(JsonPath.<String>read(corps, "$.statut")).isEqualTo(statut);
        assertThat(JsonPath.<Integer>read(corps, "$.signature.version")).isEqualTo(version);
        assertThat(JsonPath.<String>read(corps, "$.signature.signataire")).isEqualTo(Jetons.sujet(permissions("pharmacienne ATB")));
    }

    @Et("la vérification de la note est {texte}")
    public void verificationStatut(String statut) {
        assertThat(JsonPath.<String>read(verification(), "$.statut")).isEqualTo(statut);
    }

    @Et("le contenu signé est modifié directement en base")
    public void alterer() {
        var base = ContexteBdd.base();
        base.sql("ALTER TABLE intervention.version_note DISABLE TRIGGER version_note_ajout_seul").update();
        base.sql("UPDATE intervention.version_note SET contenu = ? WHERE note_id = ?::uuid").params(JEU.texte("/note/contenuFalsifie"),
                monde.identifiant("note")).update();
        base.sql("ALTER TABLE intervention.version_note ENABLE TRIGGER version_note_ajout_seul").update();
    }

    @Quand("{texte} vérifie la note")
    public void verifier(String profil) {
        executer(get(NOTES + "/" + monde.identifiant("note") + "/verification"), jeton(profil), null);
    }

    @Quand("{texte} télécharge le PDF de la note")
    public void telecharger(String profil) {
        executer(get(NOTES + "/" + monde.identifiant("note") + "/pdf"), jeton(profil), null);
    }

    @Et("le document est un PDF")
    public void estUnPdf() {
        assertThat(monde.derniere().typeContenu()).isEqualTo(MediaType.APPLICATION_PDF_VALUE);
        assertThat(monde.derniere().corps()).startsWith("%PDF-");
    }

    @Alors("le journal de preuve consigne {texte} pour la note")
    public void journalConsigne(String nature) {
        assertThat(natures()).contains(nature);
    }

    @Et("le journal de preuve ne consigne pas {texte}")
    public void journalNeConsignePas(String nature) {
        assertThat(natures()).doesNotContain(nature);
    }

    @Quand("{texte} d'un autre tenant ouvre la note")
    public void ouvrirAilleurs(String profil) {
        executer(get(NOTES + "/" + monde.identifiant("note")), Jetons.porteur(UUID.randomUUID(), permissions(profil)), null);
    }
}
