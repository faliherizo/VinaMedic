package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;

import java.util.List;
import java.util.Optional;

/**
 * Lecture de la chaîne du journal des accès pour sa vérification (EF-34, VM-21, ADR 0064) : tête et tranches lues dans un même
 * instantané de la base — une rétention ou une écriture concurrente n'y apparaît pas —, tranches sur la clé du rang.
 */
public interface ChaineJournalAccesLecture {

    /** Maillons rendus au plus par tranche. */
    int TAILLE_TRANCHE = 100;

    /** Exécute le parcours dans un instantané cohérent de la chaîne du tenant et rend son résultat. */
    @LectureComposeeBornee(borne = "tranches de 100 maillons, lues dans un seul instantané")
    <R> R parcourir(LocataireId locataire, Parcours<R> parcours);

    /** Ce que le parcours fait de l'instantané. */
    @FunctionalInterface
    interface Parcours<R> {

        R parcourir(Instantane instantane);
    }

    /** Vue figée de la chaîne d'un tenant. */
    interface Instantane {

        /** Tête enregistrée ; vide si le tenant n'a encore rien consigné. */
        Optional<TeteJournalAcces> tete();

        /** Maillons de rang compris dans {@code ]apres, jusqua]}, par rang croissant, au plus {@value #TAILLE_TRANCHE}, hors chaîne exclus. */
        @LectureComposeeBornee(borne = "≤ 100 maillons par tranche")
        List<EntreeJournalAccesVue> tranche(long apres, long jusqua);
    }
}
