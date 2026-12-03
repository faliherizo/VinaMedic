package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Le tenant signe par le certificat de son établissement, mais aucun certificat valide à cet instant n'est déclaré : 409. */
public class CertificatInvalide extends ConflitMetier {

    public static final String CODE = "intervention.note.certificat-invalide";

    public CertificatInvalide() {
        super(CODE);
    }
}
