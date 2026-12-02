package ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Objects;

/**
 * Sceau des notes (ADR 0054) : clé privée Ed25519 de la plateforme (PKCS#8, Base64) fournie par le coffre, et clés publiques retirées
 * (32 octets bruts, Base64) gardées pour vérifier les notes anciennes après une rotation. Clé absente : une paire éphémère, en
 * développement local et en essais seulement ; ailleurs, le démarrage est refusé.
 */
@ConfigurationProperties("vinamedic.notes.signature")
public record ProprietesSignatureNotes(String clePrivee, List<String> clesRetirees) {

    public ProprietesSignatureNotes {
        clePrivee = Objects.requireNonNullElse(clePrivee, "");
        clesRetirees = Objects.requireNonNullElse(clesRetirees, List.<String>of()).stream().filter(cle -> !cle.isBlank()).toList();
    }

    @Override
    public String toString() {
        return "ProprietesSignatureNotes[clePrivee=***, clesRetirees=" + clesRetirees.size() + "]";
    }
}
