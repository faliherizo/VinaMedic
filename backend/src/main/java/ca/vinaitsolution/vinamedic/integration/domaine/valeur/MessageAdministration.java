package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Contenu utile d'un RAS^O17 HL7 v2.5.1 (VM-04) ; jamais conservé tel quel hors quarantaine chiffrée (ADR 0042). Une dose par
 * RXA, avec le contexte de son ordre (ORC, TQ1/RXE, RXR) ; les codes restent ceux du système source, traduits par la pharmacie.
 */
public record MessageAdministration(String evenement, String controle, PatientTransmis patient, Optional<String> numeroVisite,
                                    List<Dose> doses) implements MessageHl7 {

    public MessageAdministration {
        Objects.requireNonNull(evenement, "evenement");
        Objects.requireNonNull(controle, "controle");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(numeroVisite, "numeroVisite");
        doses = List.copyOf(doses);
    }

    /**
     * Une dose (RXA) : identifiant chez la source (ORC-3.1, à défaut ORC-2.1, et RXA-2), ordonnance (ORC-2.1), fréquence (TQ1-3.1,
     * à défaut RXE-1.2), instant administré (RXA-3), codes et quantité (RXA-5.1, RXA-6, RXA-7.1), voie (RXR-1.1), statut
     * (RXA-20, table 0322) et action (RXA-21, table 0206) tels que reçus ; médecin prescripteur (ORC-12, VM-18) s'il est transmis.
     */
    public record Dose(String identifiant, Optional<String> ordonnance, Optional<String> frequence, LocalDateTime administreeLe,
                       Produit produit, String statut, String action, Optional<Prescripteur> prescripteur) {

        public Dose {
            Objects.requireNonNull(identifiant, "identifiant");
            Objects.requireNonNull(ordonnance, "ordonnance");
            Objects.requireNonNull(frequence, "frequence");
            Objects.requireNonNull(administreeLe, "administreeLe");
            Objects.requireNonNull(produit, "produit");
            Objects.requireNonNull(statut, "statut");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(prescripteur, "prescripteur");
        }
    }

    /** Médecin prescripteur (ORC-12, type XCN) : identifiant (ORC-12.1) et nom « famille, prénom » (ORC-12.2, ORC-12.3). */
    public record Prescripteur(String identifiant, Optional<String> nom) {

        public Prescripteur {
            Objects.requireNonNull(identifiant, "identifiant");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Ce qui a été donné, en codes de la source : médicament, quantité, unité, voie. */
    public record Produit(String codeMedicament, BigDecimal quantite, String codeUnite, String codeVoie) {

        public Produit {
            Objects.requireNonNull(codeMedicament, "codeMedicament");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(codeUnite, "codeUnite");
            Objects.requireNonNull(codeVoie, "codeVoie");
        }
    }
}
