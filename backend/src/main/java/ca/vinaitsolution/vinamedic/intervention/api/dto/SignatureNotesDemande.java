package ca.vinaitsolution.vinamedic.intervention.api.dto;

/** Stratégie de signature des notes : PLATEFORME (sceau de la plateforme) ou ETABLISSEMENT (cachet du certificat de l'établissement). */
public record SignatureNotesDemande(String strategie) {
}
