package ca.vinaitsolution.vinamedic.consommation.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Charge le jeu de référence de la fiche (§9) dans un tenant neuf, par le propriétaire, sur une connexion unique (la portée
 * « plateforme » de l'amorçage vaut pour toute la connexion). Les identifiants sont ceux du script : md5(tenant || nom).
 */
final class JeuReferenceConsommation {

    private static final String SCRIPT = "consommation/jeu-reference.sql";

    private JeuReferenceConsommation() {
    }

    static void charger(UUID tenant) throws IOException, SQLException {
        String texte;
        try (InputStream flux = new ClassPathResource(SCRIPT).getInputStream()) {
            texte = new String(flux.readAllBytes(), StandardCharsets.UTF_8).replace("{{tenant}}", tenant.toString());
        }
        executer(texte);
    }

    /** Instruction SQL du propriétaire, en portée « plateforme » (ex. une révision de DDD ajoutée après coup). */
    static void executer(String sql) throws SQLException {
        try (Connection connexion = DriverManager.getConnection(IntegrationPostgres.POSTGRES.getJdbcUrl(),
                IntegrationPostgres.POSTGRES.getUsername(), IntegrationPostgres.POSTGRES.getPassword())) {
            ScriptUtils.executeSqlScript(connexion, new ByteArrayResource(("SELECT set_config('app.portee', 'plateforme', false);\n"
                    + sql).getBytes(StandardCharsets.UTF_8)));
        }
    }

    /** Identifiant déterministe du script : md5(tenant || nom) lu comme un UUID, comme le fait PostgreSQL. */
    static UUID id(UUID tenant, String nom) {
        try {
            String hex = HexFormat.of().formatHex(MessageDigest.getInstance("MD5")
                    .digest((tenant + nom).getBytes(StandardCharsets.UTF_8)));
            return UUID.fromString(hex.substring(0, 8) + "-" + hex.substring(8, 12) + "-" + hex.substring(12, 16) + "-"
                    + hex.substring(16, 20) + "-" + hex.substring(20));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException(absent);
        }
    }
}
