package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Segment ou champ obligatoire absent ou mal formé dans un message lisible : quarantaine rejouable (09_integrations_hl7.md §2). */
public class SegmentObligatoireAbsent extends RegleMetierViolee {

    public static final String CODE = "integration.message.segment-obligatoire-absent";

    public SegmentObligatoireAbsent() {
        super(CODE);
    }
}
