package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

/**
 * Jeu de caractères d'un message (ST-15 H-5) : celui de MSH-18 s'il est {@code UNICODE UTF-8} ou {@code 8859/1}, sinon celui de
 * l'écouteur. MSH est lu en ISO-8859-1 (compatible ASCII) avant de connaître le jeu ; l'accusé est encodé dans le même jeu.
 */
public final class CodageMessage {

    private static final int MSH_18 = 17;
    private static final Map<String, Charset> JEUX_HL7 = Map.of("UNICODE UTF-8", StandardCharsets.UTF_8, "8859/1", StandardCharsets.ISO_8859_1);

    private CodageMessage() {
    }

    public static Charset jeu(byte[] trame, Charset parDefaut) {
        String brut = new String(trame, StandardCharsets.ISO_8859_1);
        return Arrays.stream(brut.split("[\\r\\n]+")).filter(ligne -> ligne.startsWith("MSH|")).findFirst()
                .map(ligne -> ligne.split("\\|", -1)).filter(champs -> champs.length > MSH_18)
                .flatMap(champs -> Optional.ofNullable(JEUX_HL7.get(champs[MSH_18].split("\\^", -1)[0].trim()))).orElse(parDefaut);
    }
}
