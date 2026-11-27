package ca.vinaitsolution.vinamedic.commun.api.controller;

import org.apache.tomcat.util.http.InvalidParameterException;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import static org.assertj.core.api.Assertions.assertThat;

/** Le cas imprévu (500) ne peut pas être provoqué par l'API sans défaut : il est vérifié ici, directement. */
class TraitementErreursControllerTest {

    @Test
    void doitRepondreUneErreurInterneSansDetailPourUnImprevu() {
        // Arrange
        TraitementErreursController controleur = new TraitementErreursController(new StaticMessageSource());
        MockHttpServletResponse reponse = new MockHttpServletResponse();
        reponse.setHeader("X-Request-Id", "correlation-0001");

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.autre(new IllegalStateException("détail interne"), reponse);

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.erreur-interne");
        assertThat(probleme.getBody().getDetail()).isNull();
        assertThat(probleme.getBody().getInstance()).hasToString("urn:vinamedic:requete:correlation-0001");
    }

    @Test
    void doitRefuserUneChaineDeRequeteMalFormeeSansErreurInterne() {
        // Arrange
        TraitementErreursController controleur = new TraitementErreursController(new StaticMessageSource());
        MockHttpServletResponse reponse = new MockHttpServletResponse();

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.parametresIllisibles(
                new InvalidParameterException("Invalid chunk starting at byte [0] with a value of [=] ignored"), reponse);

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.requete.illisible");
    }

    @Test
    void doitRefuserUneRequetePiegeeRejeteeParLePareFeuSansErreurInterne() {
        // Arrange
        TraitementErreursController controleur = new TraitementErreursController(new StaticMessageSource());
        MockHttpServletResponse reponse = new MockHttpServletResponse();

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.parametresIllisibles(new RequestRejectedException("caractère nul"), reponse);

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.requete.illisible");
    }

    @Test
    void doitNommerLeParametreObligatoireAbsent() {
        // Arrange
        TraitementErreursController controleur = new TraitementErreursController(new StaticMessageSource());

        // Act
        ResponseEntity<ProblemDetail> probleme = controleur.parametreAbsent(
                new MissingServletRequestParameterException("installationId", "UUID"), new MockHttpServletResponse());

        // Assert
        assertThat(probleme.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(probleme.getBody().getProperties()).containsEntry("code", "commun.validation.invalide");
        assertThat(probleme.getBody().getProperties().get("erreurs")).asString().contains("installationId", "commun.validation.requis");
    }
}
