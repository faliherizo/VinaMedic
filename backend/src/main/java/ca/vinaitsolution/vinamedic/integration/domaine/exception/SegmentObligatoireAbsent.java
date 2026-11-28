package ca.vinaitsolution.vinamedic.integration.domaine.exception;

/**
 * Segment ou champ obligatoire absent ou mal formé dans un message lisible : quarantaine à motif nommé (09_integrations_hl7.md §2),
 * corrigeable par la source seulement (renvoi), donc non rejouable depuis l'écran (VM-04b).
 */
public class SegmentObligatoireAbsent extends RefusDuContenu {

    public static final String CODE = "integration.message.segment-obligatoire-absent";

    public SegmentObligatoireAbsent() {
        super(CODE);
    }
}
