package ca.vinaitsolution.vinamedic.laboratoire.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une version de résultat vient d'être acceptée (ST-01 bis) ; la surveillance l'évalue dans la même unité de travail (ST-03).
 * Types neutres seulement (UUID, dates) : les valeurs de catalogue du tenant, jamais de code source ni de contenu de message.
 */
public record ResultatRecu(LocataireId locataire, UUID resultat, UUID patient, Optional<UUID> sejour, UUID typeSpecimen,
                           List<UUID> organismes, LocalDateTime preleveLe) implements EvenementDomaine {

    public ResultatRecu {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(resultat, "resultat");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(sejour, "sejour");
        Objects.requireNonNull(typeSpecimen, "typeSpecimen");
        Objects.requireNonNull(preleveLe, "preleveLe");
        organismes = List.copyOf(organismes);
    }
}
