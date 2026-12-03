package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirDepotNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;

import java.util.Arrays;
import java.util.Optional;

/**
 * Choisit la stratégie de dépôt du tenant (VM-13c, ADR 0060) : une stratégie inconnue est refusée sur son champ ; {@code HL7_MDM}
 * exige un hôte et un port valides (refus nommé sur {@code destinationDepot}), les autres n'en gardent aucun. Le NAM imprimé est
 * conservé ; les dépôts déjà créés gardent leur stratégie (R-6). Journalisé comme modification de configuration.
 */
public class DefinirDepotNotesGestionnaire {

    public static final String STRATEGIE_INCONNUE = "intervention.depot.strategie-inconnue";

    private final ParametresNotesRepository parametres;

    public DefinirDepotNotesGestionnaire(ParametresNotesRepository parametres) {
        this.parametres = parametres;
    }

    @ModificationConfiguration(domaine = "intervention.depot.parametrer")
    public void traiter(DefinirDepotNotesCommande commande) {
        StrategieDepotDossier strategie = Arrays.stream(StrategieDepotDossier.values()).filter(candidate -> candidate.name().equals(commande.strategie()))
                .findFirst().orElseThrow(() -> ValidationEchouee.surLeChamp("strategieDepot", STRATEGIE_INCONNUE));
        Optional<DestinationMllp> destination = strategie == StrategieDepotDossier.HL7_MDM ? Optional.of(destination(commande.destination()))
                : Optional.empty();
        ParametresNotes courants = parametres.lire(commande.locataire());
        parametres.enregistrer(commande.locataire(), new ParametresNotes(courants.typeAssuranceMaladie(),
                new ParametresNotes.Depot(strategie, destination)));
    }

    private static DestinationMllp destination(DefinirDepotNotesCommande.Destination saisie) {
        if (saisie.hote().isEmpty() || saisie.port().isEmpty()) {
            throw ValidationEchouee.surLeChamp("destinationDepot", ParametresNotes.Depot.DESTINATION_REQUISE);
        }
        return new DestinationMllp(saisie.hote().get(), saisie.port().get(), saisie.estTls());
    }
}
