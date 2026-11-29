package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Personne qui agit et instant de l'horloge : création d'une liste, d'une entrée, prise en charge d'un suivi. */
public record ActionDatee(Acteur auteur, Instant le) {

    public ActionDatee {
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
    }
}
