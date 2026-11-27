package ca.vinaitsolution.vinamedic.patient.application.critere;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Tri;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Critères saisis : préfixe du nom, date de naissance, valeur exacte d'un identifiant d'un type donné. */
public record CriteresRecherchePatients(Optional<String> prefixeNom, Optional<LocalDate> dateNaissance,
                                        Optional<Identifiant> identifiant, Page page) {

    public CriteresRecherchePatients {
        Objects.requireNonNull(prefixeNom, "prefixeNom");
        Objects.requireNonNull(dateNaissance, "dateNaissance");
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(page, "page");
    }

    /** Identifiant recherché : code du type et valeur saisie. */
    public record Identifiant(String codeType, String valeur) {
    }

    /** Pagination et tri demandés. */
    public record Page(Pagination pagination, Tri<ChampTriPatient> tri) {
    }
}
