package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.doublure.EmetteurSessionLocaleContrat;
import ca.vinaitsolution.vinamedic.identite.doublure.GenerateurJetonReinitialisationContrat;
import ca.vinaitsolution.vinamedic.identite.doublure.HachageMotDePasseContrat;
import ca.vinaitsolution.vinamedic.identite.infrastructure.aleatoire.adaptateur.GenerateurJetonReinitialisationAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.cryptographie.adaptateur.HachageMotDePasseAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.jeton.adaptateur.EmetteurSessionLocaleAdaptateur;
import ca.vinaitsolution.vinamedic.support.ChaineDecodageEssai;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Nested;

import java.time.Duration;

/** Suites de contrat des ports sans base de données, contre leurs adaptateurs réels (Argon2id, SHA-256, RS256). */
class ConnexionLocaleContratsAdaptateursTest {

    private static final HachageMotDePasseAdaptateur ARGON2 = new HachageMotDePasseAdaptateur(4, Duration.ofSeconds(5));

    @Nested
    class Argon2id implements HachageMotDePasseContrat {

        @Override
        public HachageMotDePasse hachage() {
            return ARGON2;
        }
    }

    @Nested
    class Sha256 implements GenerateurJetonReinitialisationContrat {

        private final GenerateurJetonReinitialisationAdaptateur generateur =
                new GenerateurJetonReinitialisationAdaptateur(GenerateurJetonReinitialisationAdaptateur.SHA_256);

        @Override
        public GenerateurJetonReinitialisation generateur() {
            return generateur;
        }
    }

    @Nested
    class Rs256 implements EmetteurSessionLocaleContrat {

        private final EmetteurSessionLocaleAdaptateur emetteur = new EmetteurSessionLocaleAdaptateur(ChaineDecodageEssai.CLE,
                new HorlogeReglable(MAINTENANT));

        @Override
        public EmetteurSessionLocale emetteur() {
            return emetteur;
        }
    }
}
