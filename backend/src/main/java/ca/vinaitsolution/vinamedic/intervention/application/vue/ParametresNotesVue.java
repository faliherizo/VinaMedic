package ca.vinaitsolution.vinamedic.intervention.application.vue;

import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Paramètres des notes du tenant : type d'identifiant imprimé comme NAM ; stratégie de dépôt et destination du moteur (VM-13c) ;
 * stratégie de signature et certificat de l'établissement (VM-13d).
 */
public record ParametresNotesVue(Optional<UUID> typeAssuranceMaladie, String strategieDepot, Optional<DestinationMllp> destinationDepot,
                                 Signature signature) {

    /** Stratégie de signature du tenant et certificat de l'établissement déclaré (VM-13d). */
    public record Signature(String strategie, Optional<CertificatVue> certificat) {

        public Signature {
            Objects.requireNonNull(strategie, "strategie");
            Objects.requireNonNull(certificat, "certificat");
        }
    }

    public ParametresNotesVue {
        Objects.requireNonNull(signature, "signature");
        Objects.requireNonNull(typeAssuranceMaladie, "typeAssuranceMaladie");
        Objects.requireNonNull(strategieDepot, "strategieDepot");
        Objects.requireNonNull(destinationDepot, "destinationDepot");
    }
}
