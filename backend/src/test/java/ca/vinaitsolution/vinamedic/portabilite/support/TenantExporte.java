package ca.vinaitsolution.vinamedic.portabilite.support;

import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tenant d'essai préparé par l'API (type NAM, un patient avec son NAM) et lecture d'une archive ZIP. */
public record TenantExporte(UUID locataire, String patient) {

    public static TenantExporte preparer(MockMvc mvc, UUID locataire, String nam) throws Exception {
        String jeton = Jetons.porteur(locataire, "referentiel.administrer", "patient.creer", "patient.lire");
        envoyer(mvc, jeton, "/api/v1/referentiels/types-identifiant", "{\"code\": \"NAM\", \"libelles\": {\"fr-CA\": \"NAM\"}, "
                + "\"portee\": \"LOCATAIRE\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 4, "
                + "\"estUnique\": false, \"exigeMotifDemasquage\": false}");
        String patient = envoyer(mvc, jeton, "/api/v1/patients", "{\"nom\": \"Portable\", \"prenom\": \"Jeanne\", \"dateNaissance\": "
                + "\"1985-04-12\", \"identifiants\": [{\"codeType\": \"NAM\", \"valeur\": \"" + nam + "\"}]}");
        return new TenantExporte(locataire, patient);
    }

    /** Fichiers de l'archive, par nom. */
    public static Map<String, byte[]> fichiers(byte[] zip) throws IOException {
        Map<String, byte[]> fichiers = new LinkedHashMap<>();
        try (ZipInputStream entrees = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entree = entrees.getNextEntry(); entree != null; entree = entrees.getNextEntry()) {
                fichiers.put(entree.getName(), entrees.readAllBytes());
            }
        }
        return fichiers;
    }

    private static String envoyer(MockMvc mvc, String jeton, String chemin, String corps) throws Exception {
        String reponse = mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }
}
