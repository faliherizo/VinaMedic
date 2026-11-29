package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.util.Objects;

/** Fichier exporté d'une liste de travail (EF-17) : nom sans extension, format, contenu. */
public record FichierListeVue(String nom, String format, byte[] contenu) {

    public FichierListeVue {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(contenu, "contenu");
    }
}
