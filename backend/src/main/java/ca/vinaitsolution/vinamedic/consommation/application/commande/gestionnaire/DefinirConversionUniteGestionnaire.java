package ca.vinaitsolution.vinamedic.consommation.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.consommation.application.commande.DefinirConversionUniteCommande;
import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionDejaDefinie;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionsTropNombreuses;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ConversionUniteId;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FacteurConversion;

import java.util.Optional;

/**
 * Définit une conversion d'unités du tenant (ADR 0047), en ajout seul : une paire déjà reliée, dans un sens ou dans l'autre, est
 * refusée (409). Journalisée au journal de configuration (ADR 0013).
 */
public class DefinirConversionUniteGestionnaire {

    /** Borne du référentiel des conversions, lu en entier par chaque calcul. */
    public static final int CONVERSIONS_MAXIMUM = 200;

    private final ConversionUniteRepository conversions;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public DefinirConversionUniteGestionnaire(ConversionUniteRepository conversions, GenerateurIdentifiant generateur,
                                              Horloge horloge) {
        this.conversions = conversions;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "consommation.conversion.definir")
    public ConversionUniteId traiter(DefinirConversionUniteCommande commande) {
        ConversionUnite.Definition definition = definition(commande);
        if (conversions.existe(commande.locataire(), definition.source(), definition.cible())) {
            throw new ConversionDejaDefinie();
        }
        if (conversions.nombre(commande.locataire()) >= CONVERSIONS_MAXIMUM) {
            throw new ConversionsTropNombreuses();
        }
        ConversionUnite conversion = new ConversionUnite(new ConversionUniteId(generateur.nouveau()), commande.locataire(),
                definition, horloge.maintenant());
        conversions.ajouter(conversion);
        return conversion.id();
    }

    private static ConversionUnite.Definition definition(DefinirConversionUniteCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeUnite> source = erreurs.champ(() -> CodeUnite.lire(commande.uniteSource(), "uniteSource"));
        Optional<CodeUnite> cible = erreurs.champ(() -> CodeUnite.lire(commande.uniteCible(), "uniteCible"));
        Optional<FacteurConversion> facteur = erreurs.champ(() -> new FacteurConversion(commande.facteur()));
        erreurs.verifier();
        return new ConversionUnite.Definition(source.orElseThrow(), cible.orElseThrow(), facteur.orElseThrow());
    }
}
