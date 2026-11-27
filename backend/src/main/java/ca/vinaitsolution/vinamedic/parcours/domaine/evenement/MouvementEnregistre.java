package ca.vinaitsolution.vinamedic.parcours.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Une admission ou un transfert vient d'être enregistré (ST-01) ; le module alerte en tire les alertes porteur dans la même unité
 * de travail (ST-05). Types neutres seulement : nature du mouvement en texte, identifiants internes, moment local.
 */
public record MouvementEnregistre(LocataireId locataire, Sujet sujet, String nature, LocalDateTime moment) implements EvenementDomaine {

    /** Patient, séjour et installation de destination. */
    public record Sujet(UUID patient, UUID sejour, UUID installation) {

        public Sujet {
            Objects.requireNonNull(patient, "patient");
            Objects.requireNonNull(sejour, "sejour");
            Objects.requireNonNull(installation, "installation");
        }
    }

    public MouvementEnregistre {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(moment, "moment");
    }
}
