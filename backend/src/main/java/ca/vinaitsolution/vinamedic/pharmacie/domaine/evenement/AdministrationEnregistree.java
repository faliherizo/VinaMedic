package ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une ligne vient d'être ajoutée à l'historique des administrations (VM-04), dans la même transaction ; {@code decision} (VM-10)
 * l'évalue. Types neutres seulement : code de l'antimicrobien et voie du tenant, jamais de code source ni de contenu de message.
 * {@code action} : {@code AJOUT}, {@code REMPLACEMENT} ou {@code ANNULATION}.
 */
public record AdministrationEnregistree(LocataireId locataire, UUID administration, UUID patient, Optional<UUID> sejour,
                                        String antimicrobienCode, String voie, LocalDate jour, String action)
        implements EvenementDomaine {

    public AdministrationEnregistree {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(administration, "administration");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(sejour, "sejour");
        Objects.requireNonNull(antimicrobienCode, "antimicrobienCode");
        Objects.requireNonNull(voie, "voie");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(action, "action");
    }
}
