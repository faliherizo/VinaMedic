package ca.vinaitsolution.vinamedic.patient.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Un identifiant masqué va être révélé à un utilisateur. Publié avant que la valeur ne soit rendue : le module audit le
 * consigne, et s'il échoue la valeur n'est pas rendue (EF-026). Ne contient jamais la valeur. Types neutres seulement (UUID,
 * texte) : un événement publié ne doit pas exposer les objets valeur internes du module.
 */
public record IdentifiantDemasque(LocataireId locataire, Acteur acteur, UUID patient, UUID identifiant,
                                  Optional<String> motif) implements EvenementDomaine {

    public IdentifiantDemasque {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(motif, "motif");
    }
}
