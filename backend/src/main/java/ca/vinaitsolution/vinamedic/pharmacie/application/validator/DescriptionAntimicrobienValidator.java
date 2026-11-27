package ca.vinaitsolution.vinamedic.pharmacie.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;

import java.util.Map;
import java.util.Optional;

/**
 * Description saisie (création comme modification) : chaque champ est construit par son objet valeur et toutes les erreurs sont
 * collectées, pour que l'administrateur corrige tout en une fois.
 */
public final class DescriptionAntimicrobienValidator {

    private DescriptionAntimicrobienValidator() {
    }

    /** Vide si un champ est invalide ; ses erreurs sont alors dans {@code erreurs}. */
    public static Optional<Antimicrobien.Description> description(ErreursValidation erreurs, Map<String, String> libelles,
                                                                  String abreviation, String codeAtc) {
        Optional<Libelles> nommee = erreurs.champ(() -> new Libelles(libelles));
        Optional<Abreviation> abregee = erreurs.champ(() -> new Abreviation(abreviation));
        Optional<CodeAtc> classee = erreurs.champ(() -> new CodeAtc(codeAtc));
        return nommee.flatMap(libelle -> abregee.flatMap(abrege -> classee.map(atc ->
                new Antimicrobien.Description(libelle, abrege, atc))));
    }
}
