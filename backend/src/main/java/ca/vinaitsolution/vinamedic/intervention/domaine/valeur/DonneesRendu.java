package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Map;
import java.util.Objects;

/** Valeurs des variables d'un modèle pour une intervention donnée (libellés déjà dans la langue du rédacteur). */
public record DonneesRendu(Map<VariableNote, String> valeurs) {

    public DonneesRendu {
        Objects.requireNonNull(valeurs, "valeurs");
        valeurs = Map.copyOf(valeurs);
    }

    @Override
    public String toString() {
        return "DonneesRendu[" + valeurs.keySet() + "]";
    }
}
