package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Contenu utile d'un message ORU HL7 v2 (ST-01 bis) ; jamais conservé tel quel (ENF-021). Un groupe {@code OBR} par résultat ;
 * les codes restent ceux du système source, traduits par le laboratoire.
 */
public record MessageOru(String evenement, String controle, PatientTransmis patient, Optional<String> numeroVisite,
                         List<Demande> demandes) implements MessageHl7 {

    public MessageOru {
        Objects.requireNonNull(evenement, "evenement");
        Objects.requireNonNull(controle, "controle");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(numeroVisite, "numeroVisite");
        demandes = List.copyOf(demandes);
    }

    /**
     * Groupe OBR : identifiant chez la source (OBR-3.1), statut (OBR-25), prélèvement, spécimen, observations codées, parent d'un
     * OBR enfant et code de l'analyse demandée (OBR-4.1, vide s'il n'est pas transmis ; VM-08).
     */
    public record Demande(String identifiant, String statut, LocalDateTime preleveLe, String codeSpecimen,
                          List<Observation> observations, Optional<Parent> parent, String codeAnalyse) {

        public Demande {
            observations = List.copyOf(observations);
            Objects.requireNonNull(parent, "parent");
            Objects.requireNonNull(codeAnalyse, "codeAnalyse");
        }
    }

    /**
     * Parent d'un OBR enfant (VM-05) : identifiant du résultat parent (OBR-29), numéro de l'isolat (OBR-26.2) et code de son
     * organisme chez la source (OBR-26.3) ; texte vide quand la source ne les transmet pas.
     */
    public record Parent(String identifiant, String isolat, String codeOrganisme) {
    }

    /**
     * OBX codée : code d'observation (OBX-3.1), code de la valeur (OBX-5.1, ou comparateur et nombre d'un type SN), et pour un
     * antibiogramme (VM-05) sous-identifiant (OBX-4), unité (OBX-6.1), interprétation (OBX-8) et méthode (OBX-17.1).
     */
    public record Observation(String code, String valeur, Detail detail) {

        public Observation {
            Objects.requireNonNull(detail, "detail");
        }

        /** OBX sans détail d'antibiogramme. */
        public Observation(String code, String valeur) {
            this(code, valeur, Detail.AUCUN);
        }
    }

    /** Champs d'une OBX qui servent l'antibiogramme (VM-05) ; vides quand la source ne les transmet pas. */
    public record Detail(String sousIdentifiant, String unite, String interpretation, String methode) {

        public static final Detail AUCUN = new Detail("", "", "", "");
    }
}
