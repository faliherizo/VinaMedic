package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.Objects;

/**
 * OBX d'un groupe OBR, en codes du système source : code d'observation (OBX-3.1), sous-identifiant (OBX-4), valeur (OBX-5), unité
 * (OBX-6.1), interprétation (OBX-8) et méthode (OBX-17.1). Un champ absent vaut le texte vide.
 */
public record ObservationSource(String code, String sousIdentifiant, String valeur, String unite, String interpretation,
                                String methode) {

    public ObservationSource {
        code = Objects.requireNonNullElse(code, "");
        sousIdentifiant = Objects.requireNonNullElse(sousIdentifiant, "");
        valeur = Objects.requireNonNullElse(valeur, "");
        unite = Objects.requireNonNullElse(unite, "");
        interpretation = Objects.requireNonNullElse(interpretation, "");
        methode = Objects.requireNonNullElse(methode, "");
    }
}
