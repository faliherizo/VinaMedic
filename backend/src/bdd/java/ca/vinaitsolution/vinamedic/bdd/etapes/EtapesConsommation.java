package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import io.cucumber.java.fr.Étantdonné;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Consommation des antimicrobiens (VM-07 : EF-08, EF-26). Jeu : {@code consommation.json}. Le jeu de référence de la fiche (§ 9,
 * juillet 2026, valeurs calculées à la main) est chargé par son script, partagé avec {@code JeuReferenceConsommationTest} : séjours,
 * mouvements, administrations et DDD datées, posés par le propriétaire en portée plateforme comme les poseraient les réceptions
 * ADT et RAS. Les indicateurs et les fenêtres d'un usager passent par l'API ; les identifiants du script (md5 du tenant et du nom)
 * sont retenus sous « unité A », « usager P2 »…
 */
public class EtapesConsommation {

    private static final String SCRIPT = "consommation/jeu-reference.sql";
    private static final List<String> NOMS = List.of("A", "B", "P1", "P2", "AMOX");
    private final Monde monde;

    public EtapesConsommation(Monde monde) {
        this.monde = monde;
    }

    @Étantdonné("les séjours, les administrations et les DDD du jeu de référence de juillet 2026")
    public void leJeuDeReference() throws SQLException {
        try (Connection connexion = DriverManager.getConnection(IntegrationPostgres.POSTGRES.getJdbcUrl(),
                IntegrationPostgres.POSTGRES.getUsername(), IntegrationPostgres.POSTGRES.getPassword())) {
            ScriptUtils.executeSqlScript(connexion, new ByteArrayResource(("SELECT set_config('app.portee', 'plateforme', false);\n"
                    + script()).getBytes(StandardCharsets.UTF_8)));
        }
        monde.retenir("unité A", id("A"));
        monde.retenir("unité B", id("B"));
        monde.retenir("usager P2", id("P2"));
    }

    private String script() {
        try (InputStream flux = new ClassPathResource(SCRIPT).getInputStream()) {
            return new String(flux.readAllBytes(), StandardCharsets.UTF_8).replace("{{tenant}}", monde.locataire().toString());
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    /** Identifiant déterministe du script : md5(tenant || nom) lu comme un UUID, comme le fait PostgreSQL. */
    private String id(String nom) {
        if (!NOMS.contains(nom)) {
            throw new IllegalArgumentException("Nom absent du jeu de référence : " + nom);
        }
        try {
            String hex = HexFormat.of().formatHex(MessageDigest.getInstance("MD5")
                    .digest((monde.locataire() + nom).getBytes(StandardCharsets.UTF_8)));
            return UUID.fromString(hex.substring(0, 8) + "-" + hex.substring(8, 12) + "-" + hex.substring(12, 16) + "-"
                    + hex.substring(16, 20) + "-" + hex.substring(20)).toString();
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException(absent);
        }
    }
}
