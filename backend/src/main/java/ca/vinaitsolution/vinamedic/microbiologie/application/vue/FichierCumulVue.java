package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

/** Fichier d'export d'un antibiogramme cumulé : nom sans renseignement personnel ni extension, format, octets. */
public record FichierCumulVue(String nom, String format, byte[] contenu) {

    public FichierCumulVue {
        contenu = contenu.clone();
    }

    @Override
    public byte[] contenu() {
        return contenu.clone();
    }
}
