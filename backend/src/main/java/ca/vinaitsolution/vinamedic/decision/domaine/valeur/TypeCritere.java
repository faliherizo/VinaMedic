package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

/**
 * Stratégies de dépistage livrées : la seule partie du dépistage qui soit du code (stratégies fermées,
 * {@code 08_referentiels_dynamiques.md} §1). Seuils, molécules, fenêtres, priorité et suggestion sont des données de la règle.
 */
public enum TypeCritere {
    DUREE_DEPASSEE(NatureAlerte.ALERTE),
    DESESCALADE_POSSIBLE(NatureAlerte.ALERTE),
    PASSAGE_IV_PO(NatureAlerte.ALERTE),
    MOLECULE_SURVEILLEE(NatureAlerte.ALERTE),
    PRESCRIPTION_HORS_PARAMETRES(NatureAlerte.AVERTISSEMENT),
    AJUSTEMENT_RENAL(NatureAlerte.ALERTE),
    PROPHYLAXIE_CHOIX(NatureAlerte.ALERTE),
    PROPHYLAXIE_MOMENT(NatureAlerte.ALERTE),
    PROPHYLAXIE_PROLONGEE(NatureAlerte.ALERTE);

    private final NatureAlerte nature;

    TypeCritere(NatureAlerte nature) {
        this.nature = nature;
    }

    public NatureAlerte nature() {
        return nature;
    }
}
