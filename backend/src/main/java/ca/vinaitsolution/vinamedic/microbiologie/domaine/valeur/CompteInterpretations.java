package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

/** Premiers isolats testés pour une molécule, par interprétation retenue (S, I, R). */
public record CompteInterpretations(int sensibles, int intermediaires, int resistants) {

    public static final CompteInterpretations AUCUN = new CompteInterpretations(0, 0, 0);

    public CompteInterpretations {
        if (sensibles < 0 || intermediaires < 0 || resistants < 0) {
            throw new IllegalArgumentException("Compte négatif");
        }
    }

    public int testes() {
        return sensibles + intermediaires + resistants;
    }

    /** Ce compte augmenté d'un isolat de cette interprétation. */
    public CompteInterpretations ajouter(Interpretation interpretation) {
        return switch (interpretation) {
            case S -> new CompteInterpretations(sensibles + 1, intermediaires, resistants);
            case I -> new CompteInterpretations(sensibles, intermediaires + 1, resistants);
            case R -> new CompteInterpretations(sensibles, intermediaires, resistants + 1);
        };
    }

    /** Somme de deux comptes. */
    public CompteInterpretations plus(CompteInterpretations autre) {
        return new CompteInterpretations(sensibles + autre.sensibles, intermediaires + autre.intermediaires,
                resistants + autre.resistants);
    }
}
