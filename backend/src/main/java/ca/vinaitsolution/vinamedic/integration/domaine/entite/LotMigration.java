package ca.vinaitsolution.vinamedic.integration.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.BilanLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.LotMigrationId;

import java.time.Instant;
import java.util.Objects;

/** Lot de migration chargé (ST-10) : connecteur, moment et rapport de réconciliation ; aucun contenu de message n'est conservé. */
public record LotMigration(LotMigrationId id, LocataireId locataire, Chargement chargement, BilanLot bilan) {

    public LotMigration {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(chargement, "chargement");
        Objects.requireNonNull(bilan, "bilan");
    }

    /** Connecteur par lequel le lot a été rejoué et moment du chargement. */
    public record Chargement(CodeConnecteur connecteur, Instant le) {

        public Chargement {
            Objects.requireNonNull(connecteur, "connecteur");
            Objects.requireNonNull(le, "le");
        }
    }
}
