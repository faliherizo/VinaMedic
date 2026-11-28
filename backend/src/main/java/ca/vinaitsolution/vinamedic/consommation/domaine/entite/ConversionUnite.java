package ca.vinaitsolution.vinamedic.consommation.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ConversionUniteId;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;

import java.time.Instant;
import java.util.Objects;

/**
 * Conversion d'unités définie par le tenant (ADR 0047) : quantité cible = quantité source × facteur. Donnée en ajout seul, jamais
 * modifiée ; deux unités distinctes (le même code n'a pas besoin de conversion).
 */
public final class ConversionUnite {

    static final String UNITES_IDENTIQUES = "consommation.conversion.unites-identiques";

    private final ConversionUniteId id;
    private final LocataireId locataire;
    private final Definition definition;
    private final Instant definieLe;

    public ConversionUnite(ConversionUniteId id, LocataireId locataire, Definition definition, Instant definieLe) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.definition = Objects.requireNonNull(definition, "definition");
        this.definieLe = Objects.requireNonNull(definieLe, "definieLe");
    }

    public ConversionUniteId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Definition definition() {
        return definition;
    }

    public Instant definieLe() {
        return definieLe;
    }

    /** La conversion telle que le calcul la lit. */
    public TableConversions.Conversion enConversion() {
        return new TableConversions.Conversion(definition.source().valeur(), definition.cible().valeur(),
                definition.facteur().valeur());
    }

    /** Unités et facteur ; deux unités identiques sont refusées sur le champ {@code uniteCible}. */
    public record Definition(CodeUnite source, CodeUnite cible, FacteurConversion facteur) {

        public Definition {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(cible, "cible");
            Objects.requireNonNull(facteur, "facteur");
            if (source.equals(cible)) {
                throw ValidationEchouee.surLeChamp("uniteCible", UNITES_IDENTIQUES);
            }
        }
    }
}
