package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;

import java.time.LocalDate;
import java.util.Objects;

/** Ce qui accompagne toute reprise : son motif, le jour civil du tenant et la modification préparée sur la version lue. */
public record CirconstancesReprise(MotifReprise motif, LocalDate aujourdhui, Modification modification) {

    public CirconstancesReprise {
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(aujourdhui, "aujourdhui");
        Objects.requireNonNull(modification, "modification");
    }
}
