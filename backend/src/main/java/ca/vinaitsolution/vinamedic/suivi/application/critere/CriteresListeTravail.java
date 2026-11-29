package ca.vinaitsolution.vinamedic.suivi.application.critere;

import java.util.Objects;

/** Tri (champ, sens) et filtre « en alerte seulement » des usagers d'une liste (EF-17) ; communs à la page et à l'export. */
public record CriteresListeTravail(ChampTriListe tri, boolean estDescendant, boolean enAlerteSeulement) {

    public static final CriteresListeTravail PAR_DEFAUT = new CriteresListeTravail(ChampTriListe.PRIORITE, false, false);

    public CriteresListeTravail {
        Objects.requireNonNull(tri, "tri");
    }
}
