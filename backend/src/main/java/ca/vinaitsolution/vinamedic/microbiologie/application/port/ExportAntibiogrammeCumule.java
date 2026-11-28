package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;

/** Format d'export d'un antibiogramme cumulé (EF-06) ; un adaptateur par format. */
public interface ExportAntibiogrammeCumule {

    /** Code du format, en minuscules ({@code csv}, {@code xlsx}). */
    String format();

    byte[] produire(AntibiogrammeCumuleVue antibiogramme);
}
