package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Données lues des modules fournisseurs pour un calcul : administrations en vigueur, référentiel des molécules (par code),
 * conversions d'unités du tenant et présences par unité.
 */
public record SourcesCalcul(List<Dose> doses, Map<String, Molecule> molecules, TableConversions conversions,
                            List<Presence> presences) {

    public SourcesCalcul {
        doses = List.copyOf(doses);
        molecules = Map.copyOf(molecules);
        Objects.requireNonNull(conversions, "conversions");
        presences = List.copyOf(presences);
    }

    /** Molécule du référentiel ; un code absent du référentiel vaut une molécule sans classe ni DDD. */
    public Molecule molecule(String code) {
        return Optional.ofNullable(molecules.get(code))
                .orElseGet(() -> new Molecule(code, Optional.empty(), Optional.empty(), List.of()));
    }
}
