package ca.vinaitsolution.vinamedic.suivi.application.critere;

import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FiltresUsagersListe;

import java.util.Objects;

/**
 * Tri (champ, sens), filtre « en alerte seulement » et filtres combinés par médecin, motif d'admission et spécialité (VM-19, VM-26)
 * des usagers d'une liste (EF-17) ; communs à la page et à l'export.
 */
public record CriteresListeTravail(ChampTriListe tri, boolean estDescendant, boolean enAlerteSeulement, FiltresUsagersListe filtres) {

    public static final CriteresListeTravail PAR_DEFAUT = new CriteresListeTravail(ChampTriListe.PRIORITE, false, false);

    public CriteresListeTravail {
        Objects.requireNonNull(tri, "tri");
        Objects.requireNonNull(filtres, "filtres");
    }

    /** Sans filtre par médecin, motif ni spécialité. */
    public CriteresListeTravail(ChampTriListe tri, boolean estDescendant, boolean enAlerteSeulement) {
        this(tri, estDescendant, enAlerteSeulement, FiltresUsagersListe.AUCUN);
    }
}
