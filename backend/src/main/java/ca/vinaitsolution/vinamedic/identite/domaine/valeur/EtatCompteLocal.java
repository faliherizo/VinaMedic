package ca.vinaitsolution.vinamedic.identite.domaine.valeur;

import java.time.Instant;
import java.util.Optional;

/**
 * État d'authentification d'un compte local : empreinte (absente tant que la personne n'a pas défini son mot de passe), génération
 * des sessions (révocation), échecs consécutifs et fin du verrouillage temporaire.
 */
public record EtatCompteLocal(Optional<EmpreinteMotDePasse> empreinte, int generation, int echecs, Optional<Instant> verrouilleJusqua) {

    public EtatCompteLocal {
        if (empreinte == null || verrouilleJusqua == null || generation < 0 || echecs < 0) {
            throw new IllegalArgumentException("état de compte local invalide");
        }
    }

    /** Compte ouvert par l'administrateur, mot de passe encore à définir. */
    public static EtatCompteLocal initial() {
        return new EtatCompteLocal(Optional.empty(), 0, 0, Optional.empty());
    }
}
