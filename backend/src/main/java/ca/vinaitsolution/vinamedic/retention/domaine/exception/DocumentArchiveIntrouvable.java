package ca.vinaitsolution.vinamedic.retention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Document absent de l'archive du tenant (404, comme celui d'un autre tenant). */
public class DocumentArchiveIntrouvable extends RessourceIntrouvable {

    public DocumentArchiveIntrouvable() {
        super("retention.archive.introuvable");
    }
}
