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

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fiche patient, identifiants typés, recherche, démasquage consigné et parcours régional (EF-004, EF-020, EF-023 à EF-027 ; A.1.7,
 * A.4.10, A.7.1, A.7.2 ; B.9.1, B.10.10). Jeu : {@code parcours.json}.
 */
public class EtapesParcoursPatients {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("parcours");
    private final Monde monde;
    private final Api api;
    private final Profils profils;
    private final EtapesCommunes communes;
    private int messages;

    public EtapesParcoursPatients(Monde monde, Api api, Profils profils, EtapesCommunes communes) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
        this.communes = communes;
    }

    @Étantdonné("la conseillère crée la fiche du patient du jeu avec son NAM")
    public void creerLaFiche() {
        monde.retenir("patient", communes.creer(conseillere(), "/api/v1/patients", "{\"nom\": \"" + JEU.texte("/patient/nom") + "\", \"prenom\": \""
                + JEU.texte("/patient/prenom") + "\", \"dateNaissance\": \"" + JEU.texte("/patient/dateNaissance") + "\", \"identifiants\": "
                + "[{\"codeType\": \"NAM\", \"valeur\": \"" + JEU.texte("/patient/nam") + "\"}]}"));
    }

    @Quand("{texte} ouvre la fiche du patient")
    public void ouvrirLaFiche(String profil) {
        api.lire(profils.jeton(profil), "/api/v1/patients/${patient}");
    }

    @Alors("la fiche présente le nom, le prénom, la date de naissance et le NAM masqué")
    public void laFicheEstPresentee() {
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<String>read(corps, "$.nom")).isEqualTo(JEU.texte("/patient/nom"));
        assertThat(JsonPath.<String>read(corps, "$.dateNaissance")).isEqualTo(JEU.texte("/patient/dateNaissance"));
        assertThat(JsonPath.<String>read(corps, "$.identifiants[0].valeurMasquee")).doesNotContain(JEU.texte("/patient/nam"))
                .endsWith(JEU.texte("/patient/nam").substring(JEU.texte("/patient/nam").length() - 4));
        assertThat(corps).doesNotContain(JEU.texte("/patient/nam"));
        monde.retenir("identifiant", JsonPath.read(corps, "$.identifiants[0].id"));
    }

    @Alors("la valeur du NAM n'est stockée qu'en chiffré dans la base")
    public void leNamEstChiffre() {
        List<byte[]> valeurs = ContexteBdd.base().sql("SELECT valeur_chiffree FROM patient.identifiant_patient WHERE locataire_id = :locataire")
                .param("locataire", monde.locataire()).query(byte[].class).list();
        assertThat(valeurs).isNotEmpty().allSatisfy(valeur -> assertThat(new String(valeur, StandardCharsets.ISO_8859_1))
                .doesNotContain(JEU.texte("/patient/nam")));
    }

    @Quand("{texte} recherche un patient par le début du nom et la date de naissance du jeu")
    public void rechercherParNom(String profil) {
        rechercher(profil, "{\"nom\": \"" + JEU.texte("/patient/prefixeNom") + "\", \"dateNaissance\": \"" + JEU.texte("/patient/dateNaissance")
                + "\"}");
    }

    @Quand("{texte} recherche un patient par le début du nom et une autre date de naissance")
    public void rechercherParNomAutreDate(String profil) {
        rechercher(profil, "{\"nom\": \"" + JEU.texte("/patient/prefixeNom") + "\", \"dateNaissance\": \""
                + JEU.texte("/patient/autreDateNaissance") + "\"}");
    }

    @Quand("{texte} recherche un patient par la valeur exacte de son NAM")
    public void rechercherParNam(String profil) {
        rechercher(profil, "{\"identifiant\": {\"codeType\": \"NAM\", \"valeur\": \"" + JEU.texte("/patient/nam") + "\"}}");
    }

    @Quand("{texte} recherche un patient par un NAM voisin")
    public void rechercherParNamVoisin(String profil) {
        rechercher(profil, "{\"identifiant\": {\"codeType\": \"NAM\", \"valeur\": \"" + JEU.texte("/patient/namVoisin") + "\"}}");
    }

    private void rechercher(String profil, String corps) {
        api.envoyer(profils.jeton(profil), "/api/v1/patients/recherches", corps);
    }

    @Alors("la recherche trouve le patient")
    public void laRechercheTrouve() {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        assertThat(JsonPath.<List<String>>read(monde.derniere().corps(), "$.elements[*].id")).containsExactly(monde.identifiant("patient"));
    }

    @Alors("la recherche ne trouve personne")
    public void laRechercheNeTrouvePersonne() {
        assertThat(JsonPath.<List<Object>>read(monde.derniere().corps(), "$.elements")).isEmpty();
    }

    @Quand("{texte} démasque le NAM avec le motif du jeu")
    public void demasquer(String profil) {
        ouvrirLaFiche("pilote");
        laFicheEstPresentee();
        api.envoyer(profils.jeton(profil), "/api/v1/patients/${patient}/identifiants/${identifiant}/demasquage", "{\"motif\": \""
                + JEU.texte("/motifDemasquage") + "\"}");
    }

    @Alors("la valeur complète du NAM est rendue")
    public void laValeurEstRendue() {
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        assertThat(JsonPath.<String>read(monde.derniere().corps(), "$.valeur")).isEqualTo(JEU.texte("/patient/nam"));
    }

    @Et("le journal des consultations consigne le démasquage, son acteur et son motif")
    public void leJournalConsigneLeDemasquage() {
        api.lire(profils.jeton("pilote"), "/api/v1/audit/consultations?debut=" + java.time.LocalDate.now().minusDays(1) + "&fin="
                + java.time.LocalDate.now().plusDays(1));
        assertThat(monde.derniere().statut()).as(monde.derniere().corps()).isEqualTo(200);
        String corps = monde.derniere().corps();
        assertThat(JsonPath.<List<String>>read(corps, "$.elements[*].motif")).contains(JEU.texte("/motifDemasquage"));
        assertThat(JsonPath.<List<String>>read(corps, "$.elements[*].patient")).contains(monde.identifiant("patient"));
    }

    @Quand("la pilote crée le type d'identifiant NAS, de sensibilité élevée")
    public void creerLeNas() {
        monde.retenir("type NAS", communes.creer(profils.jeton("pilote"), "/api/v1/referentiels/types-identifiant", JEU.json("/nas")));
    }

    @Alors("le type NAS est inactif")
    public void leNasEstInactif() {
        api.lire(profils.jeton("pilote"), "/api/v1/referentiels/types-identifiant");
        assertThat(JsonPath.<List<Boolean>>read(monde.derniere().corps(), "$[?(@.code == 'NAS')].estActif")).containsExactly(false);
    }

    @Quand("la pilote demande son activation sans justification")
    public void activerSansJustification() {
        api.envoyer(profils.jeton("pilote"), "/api/v1/referentiels/types-identifiant/${type NAS}/activation", "{}");
    }

    @Étantdonné("le patient admis à l'urgence de Hull, transféré en médecine puis sorti")
    public void leParcoursAHull() {
        recevoir("CLINIBASE-HULL", Hl7Fabrique.adt("A01", "ADT-" + (++messages)).texte(JEU.texte("/parcours/admission")));
        recevoir("CLINIBASE-HULL", Hl7Fabrique.adt("A02", "ADT-" + (++messages)).unite(JEU.texte("/parcours/transfert/unite"))
                .texte(JEU.texte("/parcours/transfert/moment")));
        recevoir("CLINIBASE-HULL", Hl7Fabrique.adt("A03", "ADT-" + (++messages)).unite(JEU.texte("/parcours/transfert/unite"))
                .texte(JEU.texte("/parcours/sortie")));
        monde.retenir("patient", ContexteBdd.base().sql("SELECT id::text FROM patient.patient WHERE locataire_id = :locataire")
                .param("locataire", monde.locataire()).query(String.class).single());
    }

    @Et("le même patient admis ensuite à l'urgence de Gatineau")
    public void admisAGatineau() {
        recevoir("CLINIBASE-GATINEAU", Hl7Fabrique.adt("A01", "ADT-" + (++messages)).identifiants("G-777^^^GATINEAU^MR~TREJ85041299^^^RAMQ^JHN")
                .visite("V-GAT-1").texte(JEU.texte("/parcours/admissionGatineau")));
    }

    @Quand("{texte} consulte les séjours du patient")
    public void consulterLesSejours(String profil) {
        api.lire(profils.jeton(profil), "/api/v1/patients/${patient}/sejours");
    }

    @Alors("le séjour de Hull retrace l'admission, le transfert et la sortie, dans l'ordre")
    public void leSejourRetraceLeParcours() {
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<List<String>>read(corps, "$[?(@.numeroVisite == 'V-1001')].mouvements[*].nature"))
                .containsExactly("ADMISSION", "TRANSFERT", "SORTIE");
    }

    @Alors("la fiche réunit les séjours des deux installations")
    public void lesDeuxSejours() {
        assertThat(JsonPath.<List<Object>>read(monde.derniere().corps(), "$")).hasSize(2);
    }

    @Et("le même patient réadmis à l'urgence de Gatineau {int} jours après sa sortie de Hull")
    public void readmisAGatineau(int jours) {
        String moment = java.time.LocalDateTime.parse(JEU.texte("/parcours/sortie"), java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmm"))
                .plusDays(jours).format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
        recevoir("CLINIBASE-GATINEAU", Hl7Fabrique.adt("A01", "ADT-" + (++messages)).identifiants("G-777^^^GATINEAU^MR~TREJ85041299^^^RAMQ^JHN")
                .visite("V-GAT-RE").texte(moment));
    }

    @Quand("{texte} calcule le taux de réadmission de Hull sur la période du jeu, avec un délai de {int} jours")
    public void calculerLeTauxDeReadmission(String profil, int delai) {
        api.lire(profils.jeton(profil), "/api/v1/parcours/readmissions?installationId=${installation HULL}&debut=" + JEU.texte("/periodeSejours/debut")
                + "&fin=" + JEU.texte("/periodeSejours/fin") + "&delaiJours=" + delai);
    }

    @Alors("le taux de réadmission est de {texte} %, pour {int} réadmission(s) sur {int} séjour(s) sorti(s)")
    public void leTauxDeReadmission(String taux, int readmissions, int sejours) {
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(new java.math.BigDecimal(String.valueOf((Object) JsonPath.read(corps, "$.taux")))).isEqualByComparingTo(taux);
        assertThat(JsonPath.<Integer>read(corps, "$.readmissions")).isEqualTo(readmissions);
        assertThat(JsonPath.<Integer>read(corps, "$.sejoursIndex")).isEqualTo(sejours);
    }

    @Quand("{texte} liste les séjours de Hull de la période, d'au moins {int} jours")
    public void listerLesSejours(String profil, int dureeMin) {
        api.lire(profils.jeton(profil), "/api/v1/parcours/sejours?installationId=${installation HULL}&debut=" + JEU.texte("/periodeSejours/debut")
                + "&fin=" + JEU.texte("/periodeSejours/fin") + "&dureeMin=" + dureeMin);
    }

    @Quand("{texte} liste les séjours de Hull de la période, de sexe {texte}, âgés de {int} à {int} ans")
    public void listerSelonLeProfil(String profil, String sexe, int minimum, int maximum) {
        api.lire(profils.jeton(profil), "/api/v1/parcours/sejours?installationId=${installation HULL}&debut=" + JEU.texte("/periodeSejours/debut")
                + "&fin=" + JEU.texte("/periodeSejours/fin") + "&sexe=" + sexe + "&ageMin=" + minimum + "&ageMax=" + maximum);
    }

    @Alors("la liste compte {int} séjour(s), chacun d’une patiente de {int} ans à l’admission")
    public void laListeCompteSelonLeProfil(int nombre, int age) {
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<List<Object>>read(corps, "$.elements")).hasSize(nombre);
        assertThat(JsonPath.<List<Integer>>read(corps, "$.elements[*].profil.age")).allSatisfy(valeur -> assertThat(valeur).isEqualTo(age));
        assertThat(JsonPath.<List<String>>read(corps, "$.elements[*].profil.sexe")).allSatisfy(sexe -> assertThat(sexe).isEqualTo("F"));
    }

    @Alors("la liste compte {int} séjour(s) de {int} jours")
    public void laListeCompte(int nombre, int duree) {
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<List<Object>>read(corps, "$.elements")).hasSize(nombre);
        assertThat(JsonPath.<List<Integer>>read(corps, "$.elements[*].dureeJours")).containsOnly(duree);
    }

    private void recevoir(String connecteur, String message) {
        api.envoyerTexte(profils.jeton("moteur d'interface"), "/api/v1/integration/connecteurs/" + connecteur + "/messages", message);
        assertThat(monde.derniere().corps()).as("message traité").contains("\"TRAITE\"");
    }

    private String conseillere() {
        return profils.jeton("pharmacienne ATB");
    }
}
