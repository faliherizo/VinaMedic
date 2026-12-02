package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;

/** Format d'export d'un antibiogramme cumulé (EF-06) ; un adaptateur par format. */
public interface ExportAntibiogrammeCumule {

    /** Code du format, en minuscules ({@code csv}, {@code xlsx}). */
    String format();

    /** Le fichier porte, avec le tableau, la période, le périmètre demandé, le seuil et la version des paramètres (VM-14b). */
    byte[] produire(AntibiogrammeCumuleVue antibiogramme, PerimetreCumulVue perimetre);
}
