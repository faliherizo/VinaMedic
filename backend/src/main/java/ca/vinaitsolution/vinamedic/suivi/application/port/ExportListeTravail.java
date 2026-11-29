package ca.vinaitsolution.vinamedic.suivi.application.port;

import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;

import java.util.List;

/** Format d'export d'une liste de travail (EF-17 : Excel) ; un adaptateur par format. */
public interface ExportListeTravail {

    /** Code du format, en minuscules ({@code xlsx}). */
    String format();

    byte[] produire(String nomListe, List<UsagerListeVue> usagers);
}
