package ca.vinaitsolution.vinamedic.commun.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinamedic.commun.application.port.RattachementIdentite;
import ca.vinaitsolution.vinamedic.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinamedic.commun.infrastructure.proprietes.ProprietesEmetteurPlateforme;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.AccesReseauFournisseur;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.DecodeurControle;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.DecodeurFournisseurs;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.DecodeurLocataireActif;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.DecodeurSujet;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ValidateurAudience;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ValidateurExpiration;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ValidateurLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ValidateurPorteePlateforme;
import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ValidateurSujet;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Jetons hors développement (MT-12 a, ADR 0036) : ceux du fournisseur de chaque tenant, inscrit par l'éditeur au registre, et ceux de
 * l'émetteur de l'éditeur, qui n'ouvrent que la console plateforme. Signature, émetteur, audience et expiration toujours contrôlées.
 */
@Configuration
@Profile("!local & !test")
public class ConfigurationJetonOidc {

    @Bean
    JwtDecoder decodeurJeton(ProprietesEmetteurPlateforme plateforme, FournisseursIdentite fournisseurs, RattachementIdentite rattachement,
                             RegistreLocataires registre) {
        JwtDecoder tenants = new DecodeurFournisseurs(fournisseurs, rattachement, new AccesReseauFournisseur(false),
                editeur(plateforme));
        return new DecodeurControle(new DecodeurLocataireActif(tenants, registre));
    }

    private static JwtDecoder editeur(ProprietesEmetteurPlateforme plateforme) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withJwkSetUri(plateforme.clesPubliques()).build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(plateforme.emetteur()),
                new ValidateurExpiration(), ValidateurAudience.obligatoire(plateforme.audience()),
                new ValidateurSujet(plateforme.revendicationSujet()), new ValidateurPorteePlateforme(), new ValidateurLocataire()));
        return new DecodeurSujet(decodeur, plateforme.revendicationSujet());
    }
}
