package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Antibiogramme du périmètre (version courante définitive, R-1 à R-3 de VM-14) candidat au titre de premier isolat : usager,
 * organisme, prélèvement et lignes (antimicrobien, interprétation) de sa version courante.
 */
public record IsolatCandidat(UUID antibiogramme, UUID patient, UUID organisme, LocalDateTime preleveLe, List<Ligne> lignes) {

    /** Une ligne de la version courante. */
    public record Ligne(CodeAntimicrobien antimicrobien, Interpretation interpretation) {

        public Ligne {
            Objects.requireNonNull(antimicrobien, "antimicrobien");
            Objects.requireNonNull(interpretation, "interpretation");
        }
    }

    public IsolatCandidat {
        Objects.requireNonNull(antibiogramme, "antibiogramme");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(organisme, "organisme");
        Objects.requireNonNull(preleveLe, "preleveLe");
        lignes = List.copyOf(lignes);
    }
}
