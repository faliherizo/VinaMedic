package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

/** Statut d'une version de résultat ; seule une correction suit un résultat final ou corrigé (ST-01 bis, règle 6). */
public enum StatutResultat {
    PRELIMINAIRE,
    FINAL,
    CORRIGE;

    public boolean estDefinitif() {
        return this != PRELIMINAIRE;
    }
}
