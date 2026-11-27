package ca.vinaitsolution.vinamedic.parcours.api.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * {@code sortiLe} et {@code uniteCouranteId} sont calculés sur les mouvements effectifs : absents (null) respectivement tant que
 * le séjour est ouvert et après la sortie. Un mouvement annulé (A12, A13) reste listé avec {@code annuleLe}.
 */
public record SejourReponse(UUID id, UUID installationId, String numeroVisite, LocalDateTime admisLe, LocalDateTime sortiLe,
                            UUID uniteCouranteId, List<MouvementReponse> mouvements, CliniqueReponse clinique) {

    /**
     * Contexte clinique (ST-16 a) : médecin traitant, spécialité et raison (code source, libellés vides si non traduit), diagnostic ;
     * chaque élément absent (null) s'il n'a pas été transmis.
     */
    public record CliniqueReponse(Medecin medecinTraitant, Code specialite, Code raisonAdmission, Diagnostic diagnostic) {
    }

    public record Medecin(String code, String nom) {
    }

    public record Code(String code, Map<String, String> libelles) {
    }

    public record Diagnostic(String code, String libelle, String systeme) {
    }

    /** {@code annuleLe} est absent (null) pour un mouvement effectif. */
    public record MouvementReponse(UUID uniteId, LocalDateTime debut, String nature, LocalDateTime annuleLe) {
    }
}
