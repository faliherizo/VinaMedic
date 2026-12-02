package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * La reprise demandée ne s'applique pas à l'état de l'historique (ADR 0057) : une DDD en vigueur ne s'annule pas (elle se corrige),
 * une DDD future ne se corrige pas (elle s'annule), un retrait non programmé ne s'annule pas.
 */
public final class RepriseImpossible extends ConflitMetier {

    public static final String DEJA_EN_VIGUEUR = "pharmacie.reprise.deja-en-vigueur";
    public static final String PAS_ENCORE_EN_VIGUEUR = "pharmacie.reprise.pas-encore-en-vigueur";
    public static final String AUCUN_RETRAIT_PROGRAMME = "pharmacie.reprise.aucun-retrait-programme";

    private RepriseImpossible(String code) {
        super(code);
    }

    public static RepriseImpossible dejaEnVigueur() {
        return new RepriseImpossible(DEJA_EN_VIGUEUR);
    }

    public static RepriseImpossible pasEncoreEnVigueur() {
        return new RepriseImpossible(PAS_ENCORE_EN_VIGUEUR);
    }

    public static RepriseImpossible aucunRetraitProgramme() {
        return new RepriseImpossible(AUCUN_RETRAIT_PROGRAMME);
    }
}
