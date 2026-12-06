package ca.vinaitsolution.vinamedic.consommation.api.dto;

/** Médecin prescripteur d'une ligne (VM-18) : identifiant chez la source, nom transmis (null s'il ne l'est pas). */
public record MedecinConsommationReponse(String identifiant, String nom) {
}
