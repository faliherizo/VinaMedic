package ca.vinaitsolution.vinamedic.rapport.application.requete;

import java.util.Objects;

/** Export d'un rapport ad hoc (EF-06) dans un format : csv, xlsx, pdf. */
public record ExporterRapportRequete(ExecuterRapportRequete rapport, String format) {

    public ExporterRapportRequete {
        Objects.requireNonNull(rapport, "rapport");
        Objects.requireNonNull(format, "format");
    }
}
