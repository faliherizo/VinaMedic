package ca.vinaitsolution.vinamedic.commun.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinamedic.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.proprietes.ProprietesEmetteurPlateforme;
import ca.vinaitsolution.vinamedic.support.FournisseurOidcEssai;
import ca.vinaitsolution.vinamedic.support.ChaineDecodageEssai;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Décodeur hors développement : audience exigée au démarrage, refus contrôlé (ADR 0036). */
class ConfigurationJetonOidcTest {

    private static final DecodeurFournisseursDoublure AUCUN = new DecodeurFournisseursDoublure();

    /** Aucun fournisseur de tenant. */
    static final class DecodeurFournisseursDoublure implements FournisseursIdentite {

        @Override
        public Optional<FournisseurIdentiteVue> actifParEmetteur(String emetteur) {
            return Optional.empty();
        }

        @Override
        public Optional<FournisseurIdentiteVue> actifDuLocataire(LocataireId locataire) {
            return Optional.empty();
        }
    }

    private final FournisseurOidcEssai essai = new FournisseurOidcEssai();

    @AfterEach
    void arreter() {
        essai.close();
    }

    private static JwtDecoder decodeur(ProprietesEmetteurPlateforme plateforme) {
        return new ConfigurationJetonOidc().decodeurJeton(plateforme, AUCUN, (tenant, identite) -> Optional.empty(),
                ChaineDecodageEssai.avecActifs(Set.of()));
    }

    @Test
    void doitRefuserUnJetonQuiNEstPasSigneParLeFournisseur() {
        // Arrange
        JwtDecoder decodeur = decodeur(new ProprietesEmetteurPlateforme("https://idp.invalid/", "https://idp.invalid/jwks", "vinamedic-api", null));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("pas.un.jeton"));
    }

    @Test
    void doitRefuserSansErreurQuandLesClesSontInjoignables() {
        // Arrange
        JwtDecoder decodeur = decodeur(new ProprietesEmetteurPlateforme("https://idp.invalid/", "http://127.0.0.1:1/jwks", "vinamedic-api", "sub"));
        String jeton = essai.signer(essai.personne("x"));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode(jeton));
    }

    @Test
    void doitRefuserDeDemarrerSansAudience() {
        // Arrange
        ProprietesEmetteurPlateforme sansAudience = new ProprietesEmetteurPlateforme("https://idp.invalid/", "https://idp.invalid/jwks", "", "sub");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> decodeur(sansAudience));
    }
}
