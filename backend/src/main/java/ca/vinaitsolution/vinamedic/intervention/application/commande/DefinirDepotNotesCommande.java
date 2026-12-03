package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/** Stratégie de dépôt du tenant (VM-13c) telle que saisie : nom de la stratégie, et pour HL7 l'hôte, le port et TLS du moteur. */
public record DefinirDepotNotesCommande(LocataireId locataire, String strategie, Destination destination) {

    /** Destination saisie ; ignorée hors HL7. */
    public record Destination(Optional<String> hote, Optional<Integer> port, boolean estTls) {

        public static final Destination AUCUNE = new Destination(Optional.empty(), Optional.empty(), false);

        public Destination {
            Objects.requireNonNull(hote, "hote");
            Objects.requireNonNull(port, "port");
        }
    }

    public DefinirDepotNotesCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(destination, "destination");
    }
}
