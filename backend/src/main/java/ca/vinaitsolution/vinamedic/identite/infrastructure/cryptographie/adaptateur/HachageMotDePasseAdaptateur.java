package ca.vinaitsolution.vinamedic.identite.infrastructure.cryptographie.adaptateur;

import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

/**
 * Argon2id (ADR 0039) : sel de 16 octets, empreinte de 32 octets, parallélisme 1, mémoire 19 Mio, 2 itérations — paramètres minimaux
 * recommandés par l'OWASP. L'empreinte factice est calculée une fois, au démarrage, avec les mêmes paramètres.
 */
public class HachageMotDePasseAdaptateur implements HachageMotDePasse {

    static final int SEL = 16;
    static final int EMPREINTE = 32;
    static final int PARALLELISME = 1;
    static final int MEMOIRE_KIO = 19 * 1024;
    static final int ITERATIONS = 2;
    private static final String FACTICE = "factice-pour-temps-constant";

    private final Argon2PasswordEncoder encodeur;
    private final String empreinteFactice;

    public HachageMotDePasseAdaptateur() {
        this(new Argon2PasswordEncoder(SEL, EMPREINTE, PARALLELISME, MEMOIRE_KIO, ITERATIONS));
    }

    HachageMotDePasseAdaptateur(Argon2PasswordEncoder encodeur) {
        this.encodeur = encodeur;
        this.empreinteFactice = encodeur.encode(FACTICE);
    }

    @Override
    public EmpreinteMotDePasse hacher(MotDePasse motDePasse) {
        return new EmpreinteMotDePasse(encodeur.encode(motDePasse.reveler()));
    }

    @Override
    public boolean verifier(MotDePasse motDePasse, EmpreinteMotDePasse empreinte) {
        return encodeur.matches(motDePasse.reveler(), empreinte.valeur());
    }

    @Override
    public void verifierFactice(MotDePasse motDePasse) {
        encodeur.matches(motDePasse.reveler(), empreinteFactice);
    }
}
