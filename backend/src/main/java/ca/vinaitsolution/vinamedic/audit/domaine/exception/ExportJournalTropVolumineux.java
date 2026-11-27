package ca.vinaitsolution.vinamedic.audit.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La période demandée compte plus d'entrées que l'export n'en remet (MT-05, règle 5) : la réduire. */
public class ExportJournalTropVolumineux extends RegleMetierViolee {

    public static final String CODE = "audit.journal.export-trop-volumineux";

    public ExportJournalTropVolumineux() {
        super(CODE);
    }
}
