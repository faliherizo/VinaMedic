package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Version courante d'un antibiogramme de l'usager (VM-05) : prélèvement, statut et interprétation S/I/R par antimicrobien. */
public record ResultatAntibiogramme(LocalDateTime preleveLe, String statut, Map<String, String> interpretations) {

    static final Set<String> DEFINITIFS = Set.of("FINAL", "CORRIGE");
    static final String SENSIBLE = "S";

    public ResultatAntibiogramme {
        Objects.requireNonNull(preleveLe, "preleveLe");
        Objects.requireNonNull(statut, "statut");
        interpretations = Map.copyOf(interpretations);
    }

    /** Un antibiogramme préliminaire ne suffit pas à conseiller une désescalade. */
    public boolean estDefinitif() {
        return DEFINITIFS.contains(statut);
    }

    public boolean estSensibleA(String molecule) {
        return SENSIBLE.equals(interpretations.get(molecule));
    }
}
