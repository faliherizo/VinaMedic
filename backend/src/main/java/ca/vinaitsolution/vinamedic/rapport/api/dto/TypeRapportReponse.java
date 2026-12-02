package ca.vinaitsolution.vinamedic.rapport.api.dto;

import java.util.List;

/** Type de rapport du catalogue : filtres admis, regroupements proposés. */
public record TypeRapportReponse(String type, List<String> filtres, List<String> regroupements) {
}
