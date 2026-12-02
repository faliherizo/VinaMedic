package ca.vinaitsolution.vinamedic.rapport.api.dto;

import java.util.List;

/** Tableau d'un rapport : colonnes (code de libellé, nature TEXTE ou NOMBRE) et lignes, nombres en notation décimale neutre. */
public record TableauRapportReponse(String type, List<ColonneRapportReponse> colonnes, List<List<String>> lignes) {

    /** Une colonne du tableau. */
    public record ColonneRapportReponse(String code, String nature) {
    }
}
