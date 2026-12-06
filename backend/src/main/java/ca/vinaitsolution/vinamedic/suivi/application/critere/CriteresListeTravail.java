package ca.vinaitsolution.vinamedic.suivi.application.critere;

import java.util.Objects;
import java.util.Optional;

/**
 * Tri (champ, sens), filtre « en alerte seulement » et filtre par motif d'admission (code PV2-3, VM-19) des usagers d'une liste
 * (EF-17) ; communs à la page et à l'export. Un usager sans séjour ou sans motif reçu ne répond pas au filtre par motif.
 */
public record CriteresListeTravail(ChampTriListe tri, boolean estDescendant, boolean enAlerteSeulement, Optional<String> motif) {

    public static final CriteresListeTravail PAR_DEFAUT = new CriteresListeTravail(ChampTriListe.PRIORITE, false, false);

    public CriteresListeTravail {
        Objects.requireNonNull(tri, "tri");
        Objects.requireNonNull(motif, "motif");
    }

    /** Sans filtre par motif. */
    public CriteresListeTravail(ChampTriListe tri, boolean estDescendant, boolean enAlerteSeulement) {
        this(tri, estDescendant, enAlerteSeulement, Optional.empty());
    }

    /** L'usager répond-il au filtre par motif (aucun filtre : toujours) ? */
    public boolean retientMotif(Optional<String> motifRecu) {
        return motif.isEmpty() || motif.equals(motifRecu);
    }
}
