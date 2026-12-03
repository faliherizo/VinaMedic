package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;

import java.util.Objects;
import java.util.Optional;

/**
 * Envoi d'un document au moteur d'interface de l'établissement (VM-13c, ADR 0060 : HL7 MDM^T02 / T10 par MLLP). Ne lève jamais pour un
 * échec du transport ou un refus : il rend un accusé négatif motivé par un code stable, que le dépôt consigne avant un nouvel essai.
 */
public interface EnvoiDossierUsager {

    /** Motifs d'échec stables (aucune donnée du message, aucun détail réseau). */
    String DESTINATION_NON_PERMISE = "destination-non-permise";
    String CONNEXION_IMPOSSIBLE = "connexion-impossible";
    String DELAI_DEPASSE = "delai-depasse";
    String ACCUSE_ILLISIBLE = "accuse-illisible";
    String DOCUMENT_TROP_VOLUMINEUX = "document-trop-volumineux";

    Accuse envoyer(DestinationMllp destination, DocumentDeposeVue document);

    /** Accepté (MSA-1 = AA) avec l'identifiant du message, ou refusé avec un motif ({@code AE}, {@code AR} ou un code ci-dessus). */
    record Accuse(boolean estAccepte, Optional<String> controle, Optional<String> motif) {

        public Accuse {
            Objects.requireNonNull(controle, "controle");
            Objects.requireNonNull(motif, "motif");
        }

        public static Accuse accepte(String controle) {
            return new Accuse(true, Optional.of(controle), Optional.empty());
        }

        public static Accuse refuse(String motif) {
            return new Accuse(false, Optional.empty(), Optional.of(motif));
        }
    }
}
