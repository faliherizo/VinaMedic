package ca.vinaitsolution.vinamedic.bdd.socle;

import io.cucumber.spring.ScenarioScope;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Appels de l'API réelle (chaîne de sécurité comprise) au nom d'un profil ; la réponse est retenue par le monde du scénario. */
@ScenarioScope
public class Api {

    private final MockMvc mvc;
    private final Monde monde;

    public Api(MockMvc mvc, Monde monde) {
        this.mvc = mvc;
        this.monde = monde;
    }

    public Monde.Reponse lire(String jeton, String chemin) {
        return executer(get(monde.remplir(chemin)), jeton);
    }

    public Monde.Reponse envoyer(String jeton, String chemin, String corpsJson) {
        return executer(post(monde.remplir(chemin)).contentType(MediaType.APPLICATION_JSON).content(monde.remplir(corpsJson)), jeton);
    }

    public Monde.Reponse envoyerTexte(String jeton, String chemin, String texte) {
        return executer(post(monde.remplir(chemin)).contentType(MediaType.TEXT_PLAIN).content(texte), jeton);
    }

    private Monde.Reponse executer(MockHttpServletRequestBuilder requete, String jeton) {
        try {
            var resultat = mvc.perform(jeton.isEmpty() ? requete : requete.header(HttpHeaders.AUTHORIZATION, jeton)).andReturn().getResponse();
            Monde.Reponse reponse = new Monde.Reponse(resultat.getStatus(), resultat.getContentAsString(StandardCharsets.UTF_8),
                    String.valueOf(resultat.getContentType()), String.valueOf(resultat.getHeader(HttpHeaders.CONTENT_DISPOSITION)));
            monde.repondu(reponse);
            return reponse;
        } catch (Exception erreur) {
            throw new IllegalStateException("Requête impossible : " + erreur.getMessage(), erreur);
        }
    }
}
