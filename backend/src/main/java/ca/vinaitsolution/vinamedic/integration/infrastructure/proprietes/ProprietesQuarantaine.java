package ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Base64;

/**
 * Clé maîtresse (256 bits, Base64) dont dérive, par tenant et pour le seul usage « quarantaine », la clé qui chiffre le contenu
 * des messages en exception (VM-04, ADR 0042). Même secret que les identifiants patient (coffre de secrets), clé dérivée
 * distincte : un contenu ne se déchiffre jamais avec la clé d'un autre usage ni d'un autre tenant.
 */
@ConfigurationProperties("vinamedic.chiffrement")
public record ProprietesQuarantaine(String cleMaitresse) {

    static final int OCTETS = 32;

    public ProprietesQuarantaine {
        if (cleMaitresse == null || Base64.getDecoder().decode(cleMaitresse).length != OCTETS) {
            throw new IllegalArgumentException("vinamedic.chiffrement.cle-maitresse doit contenir 32 octets encodés en Base64");
        }
    }

    public byte[] octetsCleMaitresse() {
        return Base64.getDecoder().decode(cleMaitresse);
    }
}
