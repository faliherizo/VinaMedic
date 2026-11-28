package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/**
 * Une administration reçue ne peut pas être enregistrée : son code stable devient le motif de quarantaine du message (rejouable
 * après correction, ADR 0042). Jamais de valeur par défaut pour un code source sans correspondance.
 */
public final class AdministrationRefusee extends RegleMetierViolee {

    public static final String MEDICAMENT = "pharmacie.administration.medicament-sans-correspondance";
    public static final String ANTIMICROBIEN = "pharmacie.administration.antimicrobien-inconnu";
    public static final String VOIE = "pharmacie.administration.voie-sans-correspondance";
    public static final String UNITE = "pharmacie.administration.unite-sans-correspondance";
    public static final String ORIGINALE = "pharmacie.administration.originale-inconnue";
    public static final String DEJA_ANNULEE = "pharmacie.administration.deja-annulee";

    private AdministrationRefusee(String code) {
        super(code);
    }

    public static AdministrationRefusee medicamentSansCorrespondance() {
        return new AdministrationRefusee(MEDICAMENT);
    }

    public static AdministrationRefusee antimicrobienInconnu() {
        return new AdministrationRefusee(ANTIMICROBIEN);
    }

    public static AdministrationRefusee voieSansCorrespondance() {
        return new AdministrationRefusee(VOIE);
    }

    public static AdministrationRefusee uniteSansCorrespondance() {
        return new AdministrationRefusee(UNITE);
    }

    /** Une correction (remplacement, annulation) vise une administration sans ligne en vigueur. */
    public static AdministrationRefusee originaleInconnue() {
        return new AdministrationRefusee(ORIGINALE);
    }

    /** Nouvel ajout d'une administration déjà reçue puis annulée : jamais de « résurrection » sous le même identifiant (ADR 0042). */
    public static AdministrationRefusee dejaAnnulee() {
        return new AdministrationRefusee(DEJA_ANNULEE);
    }
}
