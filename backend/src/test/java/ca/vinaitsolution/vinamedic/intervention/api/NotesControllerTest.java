package ca.vinaitsolution.vinamedic.intervention.api;

import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Notes évolutives de bout en bout sur PostgreSQL réel (VM-13, EF-14 à EF-16) : modèles, génération, versions (If-Match), signature
 * après ressaisie du mot de passe, vérification (altération en base détectée), impression consignée, permissions, autre tenant.
 */
class NotesControllerTest extends IntegrationPostgres {

    private static final String MODELES = "/api/v1/intervention/modeles-notes";
    private static final String NOTES = "/api/v1/intervention/notes";
    private static final String BON = "Hopital-2026";
    private static final String[] PERMISSIONS = {"intervention.lire", "intervention.creer", "intervention.modele.administrer",
            "intervention.note.rediger", "intervention.note.signer", "intervention.note.imprimer"};

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(locataire, PERMISSIONS);
    private final String lectrice = Jetons.porteur(locataire, "intervention.lire");
    private final String voisine = Jetons.porteur(UUID.randomUUID(), PERMISSIONS);
    private final DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);

    @Autowired
    private HachageMotDePasse hachage;

    @BeforeEach
    void preparer() {
        donnees.usager(patient);
        donnees.catalogues();
        donnees.typesDocuments();
        String sujet = Jetons.sujet(PERMISSIONS);
        proprietaire().sql("INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe) "
                + "VALUES (:t::uuid, md5(:t || :s)::uuid, 'pharm@cisss.qc.ca', :e)").param("t", locataire.toString()).param("s", sujet)
                .param("e", hachage.hacher(new MotDePasse(BON)).valeur()).update();
        proprietaire().sql("INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, "
                + "verrouillage_minutes, validite_lien_minutes, longueur_minimale) VALUES (:t, true, 5, 15, 15, 8)").param("t", locataire)
                .update();
        proprietaire().sql("INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES (:t, :i, '127.0.0.0/8', "
                + "'Machine locale')").param("t", locataire).param("i", UUID.randomUUID()).update();
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String version, String corps) throws Exception {
        MockHttpServletRequestBuilder avecCorps = requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps);
        return mvc.perform(version == null ? avecCorps : avecCorps.header(HttpHeaders.IF_MATCH, version));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private static String modele(String code, String typeDocument) {
        return "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"Révision\"}, \"typeDocument\": \"" + typeDocument
                + "\", \"corps\": \"Le {{date}} : {{type}}. {{recommandation}}\", \"estActif\": true}";
    }

    private String modeleCree() throws Exception {
        String chemin = envoyer(post(MODELES), pharmacienne, null, modele("REVISION", "NOTE-ATB")).andExpect(status().isCreated())
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        return chemin.substring(chemin.lastIndexOf('/') + 1);
    }

    private String noteGeneree() throws Exception {
        String intervention = JsonPath.read(envoyer(post("/api/v1/intervention/interventions"), pharmacienne, null,
                "{\"patientId\": \"" + patient + "\", \"type\": \"DESESCALADE\", \"recommandation\": \"Passer à la ceftriaxone\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        String chemin = envoyer(post("/api/v1/intervention/interventions/" + intervention + "/notes"), pharmacienne, null,
                "{\"modeleId\": \"" + modeleCree() + "\"}").andExpect(status().isCreated()).andReturn().getResponse()
                .getHeader(HttpHeaders.LOCATION);
        return chemin.substring(chemin.lastIndexOf('/') + 1);
    }

    private String signer(String note, String version, String motDePasse) throws Exception {
        return envoyer(post(NOTES + "/" + note + "/signature"), pharmacienne, version, "{\"motDePasse\": \"" + motDePasse + "\"}")
                .andReturn().getResponse().getHeader(HttpHeaders.ETAG);
    }

    private List<String> natures() {
        return proprietaire().sql("SELECT nature FROM audit.consultation_sensible WHERE locataire_id = :t AND nature LIKE 'NOTE_%' "
                + "ORDER BY horodatage").param("t", locataire).query(String.class).list();
    }

    @Test
    void doitCreerModifierEtListerUnModeleSurLaVersionLue() throws Exception {
        // Arrange
        String modele = modeleCree();

        // Act
        ResultActions modification = envoyer(put(MODELES + "/" + modele), pharmacienne, "\"0\"",
                "{\"libelles\": {\"fr-CA\": \"Révision brève\"}, \"typeDocument\": \"NOTE-ATB\", \"corps\": \"Texte\", \"estActif\": false}");

        // Assert
        modification.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(lectrice, MODELES).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("REVISION")).andExpect(jsonPath("$[0].estActif").value(false))
                .andExpect(jsonPath("$[0].libelles.fr-CA").value("Révision brève"));
    }

    @Test
    void doitProposerLesTypesDeDocumentDuCatalogueDesigneParOrdreAvecLeurEtat() throws Exception {
        // Act
        ResultActions types = lire(lectrice, "/api/v1/intervention/types-documents");

        // Assert
        types.andExpect(status().isOk()).andExpect(jsonPath("$[*].code", contains("NOTE-ATB", "ANCIEN")))
                .andExpect(jsonPath("$[0].libelles.fr-CA").value("Note d'antibiogouvernance"))
                .andExpect(jsonPath("$[0].estEnVigueur").value(true)).andExpect(jsonPath("$[1].estEnVigueur").value(false));
    }

    @Test
    void doitRefuserLesTypesDeDocumentSansPermissionDeLectureNiDAdministration() throws Exception {
        // Act
        ResultActions types = lire(Jetons.porteur(locataire, "intervention.note.signer"), "/api/v1/intervention/types-documents");

        // Assert
        types.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserUneModificationDeModeleSurUneVersionDepasseeOuSansIfMatch() throws Exception {
        // Arrange
        String modele = modeleCree();
        envoyer(put(MODELES + "/" + modele), pharmacienne, "\"0\"", modele("REVISION", "NOTE-ATB")).andExpect(status().isNoContent());

        // Act
        ResultActions depassee = envoyer(put(MODELES + "/" + modele), pharmacienne, "\"0\"", modele("REVISION", "NOTE-ATB"));

        // Assert
        depassee.andExpect(status().isConflict());
        envoyer(put(MODELES + "/" + modele), pharmacienne, null, modele("REVISION", "NOTE-ATB")).andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitNommerChaqueChampInvalideDUnModeleEtRefuserUnCodeExistant() throws Exception {
        // Arrange
        modeleCree();

        // Act
        ResultActions invalide = envoyer(post(MODELES), pharmacienne, null, "{\"code\": \"bas\", \"libelles\": {}, \"typeDocument\": "
                + "\"ANCIEN\", \"corps\": \"{{inconnue}}\"}");

        // Assert
        invalide.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(4)));
        envoyer(post(MODELES), pharmacienne, null, modele("REVISION", "NOTE-ATB")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("intervention.modele.code-existant"));
    }

    @Test
    void doitReserverLAdministrationDesModelesASaPermission() throws Exception {
        // Act
        ResultActions refus = envoyer(post(MODELES), lectrice, null, modele("REVISION", "NOTE-ATB"));

        // Assert
        refus.andExpect(status().isForbidden());
        lire(lectrice, "/api/v1/intervention/parametres-notes").andExpect(status().isForbidden());
    }

    @Test
    void doitDesignerPuisRelireLeTypeImprimeCommeNam() throws Exception {
        // Arrange
        UUID type = UUID.randomUUID();

        // Act
        ResultActions designation = envoyer(put("/api/v1/intervention/parametres-notes"), pharmacienne, null,
                "{\"typeAssuranceMaladie\": \"" + type + "\"}");

        // Assert
        designation.andExpect(status().isNoContent());
        lire(pharmacienne, "/api/v1/intervention/parametres-notes").andExpect(jsonPath("$.typeAssuranceMaladie").value(type.toString()));
    }

    @Test
    void doitGenererPuisModifierUneNoteSurLaVersionLue() throws Exception {
        // Arrange
        String note = noteGeneree();

        // Act
        ResultActions modification = envoyer(put(NOTES + "/" + note), pharmacienne, "\"0\"", "{\"contenu\": \"Texte revu\"}");

        // Assert
        modification.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(lectrice, NOTES + "/" + note).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.etat").value("BROUILLON")).andExpect(jsonPath("$.versions", hasSize(2)))
                .andExpect(jsonPath("$.versions[0].contenu").value(org.hamcrest.Matchers.startsWith("Le ")))
                .andExpect(jsonPath("$.versions[1].contenu").value("Texte revu"));
        assertThat(natures()).containsExactly("NOTE_GENEREE", "NOTE_MODIFIEE");
    }

    @Test
    void doitSignerApresLaRessaisieDuMotDePasseEtVerifierIntacte() throws Exception {
        // Arrange
        String note = noteGeneree();

        // Act
        String etiquette = signer(note, "\"0\"", BON);

        // Assert
        assertThat(etiquette).isEqualTo("\"1\"");
        lire(lectrice, NOTES + "/" + note + "/verification").andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("INTACTE"))
                .andExpect(jsonPath("$.signature.version").value(1)).andExpect(jsonPath("$.signature.algorithme").value("Ed25519"));
        lire(lectrice, "/api/v1/intervention/interventions/" + proprietaire().sql("SELECT intervention_id FROM intervention.note "
                + "WHERE id = :n").param("n", UUID.fromString(note)).query(UUID.class).single() + "/notes")
                .andExpect(jsonPath("$[0].etat").value("SIGNEE"));
        assertThat(natures()).containsExactly("NOTE_GENEREE", "NOTE_SIGNEE");
    }

    @Test
    void doitRefuserUnMotDePasseFauxPuisUneSecondeSignatureDeLaMemeVersion() throws Exception {
        // Arrange
        String note = noteGeneree();
        ResultActions faux = envoyer(post(NOTES + "/" + note + "/signature"), pharmacienne, "\"0\"", "{\"motDePasse\": \"Mauvais-1\"}");
        faux.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("intervention.note.signature-refusee"));
        signer(note, "\"0\"", BON);

        // Act
        ResultActions seconde = envoyer(post(NOTES + "/" + note + "/signature"), pharmacienne, "\"1\"", "{\"motDePasse\": \"" + BON + "\"}");

        // Assert
        seconde.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("intervention.note.deja-signee"));
    }

    @Test
    void doitDetecterUneAlterationFaiteEnBaseEnContournantLesDeclencheurs() throws Exception {
        // Arrange
        String note = noteGeneree();
        signer(note, "\"0\"", BON);
        proprietaire().sql("ALTER TABLE intervention.version_note DISABLE TRIGGER version_note_ajout_seul").update();
        proprietaire().sql("UPDATE intervention.version_note SET contenu = 'Texte falsifié' WHERE note_id = :n").param("n", UUID.fromString(note))
                .update();
        proprietaire().sql("ALTER TABLE intervention.version_note ENABLE TRIGGER version_note_ajout_seul").update();

        // Act
        ResultActions verification = lire(lectrice, NOTES + "/" + note + "/verification");

        // Assert
        verification.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("ALTEREE"));
    }

    @Test
    void doitRefuserToutAjoutSeulViole() throws Exception {
        // Arrange
        String note = noteGeneree();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE intervention.version_note SET contenu = 'x' WHERE note_id = :n")
                .param("n", UUID.fromString(note)).update()).rootCause().hasMessageContaining("ajout seul");
    }

    @Test
    void doitConsignerLImpressionPuisServirUnPdfJamaisMisEnCache() throws Exception {
        // Arrange
        String note = noteGeneree();

        // Act
        ResultActions pdf = lire(pharmacienne, NOTES + "/" + note + "/pdf");

        // Assert
        pdf.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.startsWith("attachment")));
        assertThat(pdf.andReturn().getResponse().getContentAsByteArray()).startsWith('%', 'P', 'D', 'F');
        assertThat(natures()).containsExactly("NOTE_GENEREE", "NOTE_IMPRIMEE");
    }

    @Test
    void doitReserverImpressionEtSignatureASesPermissionsEtCacherLesNotesDUnAutreTenant() throws Exception {
        // Arrange
        String note = noteGeneree();

        // Act
        ResultActions impression = lire(lectrice, NOTES + "/" + note + "/pdf");

        // Assert
        impression.andExpect(status().isForbidden());
        envoyer(post(NOTES + "/" + note + "/signature"), lectrice, "\"0\"", "{\"motDePasse\": \"" + BON + "\"}")
                .andExpect(status().isForbidden());
        lire(voisine, NOTES + "/" + note).andExpect(status().isNotFound());
        lire(voisine, NOTES + "/" + note + "/verification").andExpect(status().isNotFound());
        assertThat(natures()).containsExactly("NOTE_GENEREE");
    }

    @Test
    void doitRefuserLaSignatureDemandeeHorsDesPlagesInternes() throws Exception {
        // Arrange
        String note = noteGeneree();

        // Act
        ResultActions horsReseau = mvc.perform(post(NOTES + "/" + note + "/signature").header(HttpHeaders.AUTHORIZATION, pharmacienne)
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON).content("{\"motDePasse\": \"" + BON + "\"}")
                .with(requete -> {
                    requete.setRemoteAddr("203.0.113.9");
                    return requete;
                }));

        // Assert
        horsReseau.andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("intervention.note.reauthentification-indisponible"));
    }
}
