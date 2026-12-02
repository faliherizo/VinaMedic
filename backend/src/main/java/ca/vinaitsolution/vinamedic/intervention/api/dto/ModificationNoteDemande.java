package ca.vinaitsolution.vinamedic.intervention.api.dto;

/** Nouvelle version du texte de la note. */
public record ModificationNoteDemande(String contenu) {

    @Override
    public String toString() {
        return "ModificationNoteDemande[***]";
    }
}
