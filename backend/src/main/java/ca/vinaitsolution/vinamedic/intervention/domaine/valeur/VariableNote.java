package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Variables qu'un modèle de note peut citer ({{type}}, …) : ensemble fermé, défini par le code, que le rendu remplace par des
 * données de l'intervention. Le texte qui les entoure, lui, est une donnée du tenant (ADR 0005).
 */
public enum VariableNote {
    TYPE("type"),
    RECOMMANDATION("recommandation"),
    RESULTAT("resultat"),
    DATE("date");

    private final String nom;

    VariableNote(String nom) {
        this.nom = nom;
    }

    public String nom() {
        return nom;
    }

    public static Optional<VariableNote> parNom(String nom) {
        return Arrays.stream(values()).filter(variable -> variable.nom.equals(nom)).findFirst();
    }
}
