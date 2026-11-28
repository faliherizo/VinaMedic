package ca.vinaitsolution.vinamedic.consommation.domaine.service;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DddDatee;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Molecule;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MotifNonCalculable;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Optional;

/**
 * Nombre de DDD d'une administration : quantité convertie dans l'unité de la DDD de sa voie en vigueur à son jour, divisée par
 * la quantité de cette DDD, en {@code DECIMAL128} (34 chiffres significatifs : aucun arrondi qui compte au centième). Sans DDD en
 * vigueur ou sans conversion : motif (ADR 0047).
 */
public final class ValorisationDdd {

    public static final MathContext PRECISION = MathContext.DECIMAL128;

    private ValorisationDdd() {
    }

    public static Valorisation valoriser(Dose dose, Molecule molecule, TableConversions conversions) {
        Optional<DddDatee> ddd = molecule.dddEnVigueur(dose.voie(), dose.jour());
        if (ddd.isEmpty()) {
            return Valorisation.sans(MotifNonCalculable.DDD_ABSENTE);
        }
        Optional<BigDecimal> quantite = conversions.convertir(dose.produit().quantite(), dose.produit().unite(),
                ddd.get().unite());
        return quantite.map(convertie -> Valorisation.de(convertie.divide(ddd.get().quantite(), PRECISION)))
                .orElseGet(() -> Valorisation.sans(MotifNonCalculable.UNITE_NON_CONVERTIBLE));
    }
}
