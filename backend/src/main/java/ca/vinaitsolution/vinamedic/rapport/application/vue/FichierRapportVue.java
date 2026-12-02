package ca.vinaitsolution.vinamedic.rapport.application.vue;

import java.util.Objects;

/** Fichier exporté d'un rapport : nom proposé, type de média et contenu. */
public record FichierRapportVue(String nom, String typeMedia, byte[] contenu) {

    public FichierRapportVue {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(typeMedia, "typeMedia");
        contenu = contenu.clone();
    }

    @Override
    public byte[] contenu() {
        return contenu.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof FichierRapportVue fichier && nom.equals(fichier.nom) && typeMedia.equals(fichier.typeMedia)
                && java.util.Arrays.equals(contenu, fichier.contenu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nom, typeMedia, java.util.Arrays.hashCode(contenu));
    }

    @Override
    public String toString() {
        return "FichierRapportVue[" + nom + ", " + contenu.length + " octets]";
    }
}
