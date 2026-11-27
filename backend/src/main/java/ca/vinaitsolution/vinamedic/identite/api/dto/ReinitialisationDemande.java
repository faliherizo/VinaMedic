package ca.vinaitsolution.vinamedic.identite.api.dto;

/** « Mot de passe oublié » : organisation et identifiant de la personne. */
public record ReinitialisationDemande(String organisation, String identifiant) {
}
