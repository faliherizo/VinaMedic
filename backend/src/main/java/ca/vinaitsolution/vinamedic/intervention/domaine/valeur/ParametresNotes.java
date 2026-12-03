package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Paramètres des notes du tenant (EF-16) : type d'identifiant dont la valeur est imprimée comme numéro d'assurance maladie (NAM),
 * vide : la note s'imprime sans NAM, ce que le PDF signale ; dépôt au dossier de l'usager (VM-13c, ADR 0060) ; qui scelle les
 * signatures (VM-13d, ADR 0061).
 */
public record ParametresNotes(Optional<UUID> typeAssuranceMaladie, Depot depot, StrategieSignature signature) {

    public static final ParametresNotes AUCUN = new ParametresNotes(Optional.empty());

    /** Stratégie de dépôt ; {@code HL7_MDM} exige la destination du moteur d'interface, les autres n'en ont aucune. */
    public record Depot(StrategieDepotDossier strategie, Optional<DestinationMllp> destination) {

        public static final String DESTINATION_REQUISE = "intervention.depot.destination-requise";
        public static final Depot AUCUN = new Depot(StrategieDepotDossier.AUCUN, Optional.empty());

        public Depot {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(destination, "destination");
            if ((strategie == StrategieDepotDossier.HL7_MDM) != destination.isPresent()) {
                throw ValidationEchouee.surLeChamp("destinationDepot", DESTINATION_REQUISE);
            }
        }
    }

    public ParametresNotes {
        Objects.requireNonNull(typeAssuranceMaladie, "typeAssuranceMaladie");
        Objects.requireNonNull(depot, "depot");
        Objects.requireNonNull(signature, "signature");
    }

    /** Scellées par la plateforme. */
    public ParametresNotes(Optional<UUID> typeAssuranceMaladie, Depot depot) {
        this(typeAssuranceMaladie, depot, StrategieSignature.PLATEFORME);
    }

    /** Sans dépôt automatique, scellées par la plateforme. */
    public ParametresNotes(Optional<UUID> typeAssuranceMaladie) {
        this(typeAssuranceMaladie, Depot.AUCUN);
    }

    /** Les mêmes paramètres avec un autre type d'identifiant imprimé. */
    public ParametresNotes avecTypeAssuranceMaladie(Optional<UUID> type) {
        return new ParametresNotes(type, depot, signature);
    }

    /** Les mêmes paramètres avec une autre stratégie de dépôt. */
    public ParametresNotes avecDepot(Depot autre) {
        return new ParametresNotes(typeAssuranceMaladie, autre, signature);
    }

    /** Les mêmes paramètres avec une autre stratégie de signature. */
    public ParametresNotes avecSignature(StrategieSignature autre) {
        return new ParametresNotes(typeAssuranceMaladie, depot, autre);
    }
}
