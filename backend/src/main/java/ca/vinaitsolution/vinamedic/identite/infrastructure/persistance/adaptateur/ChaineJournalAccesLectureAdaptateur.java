package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.JournalAccesDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.TeteJournalAccesDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Chaîne du journal des accès relue dans la portée du tenant, pour sa vérification (EF-34, VM-21) : une seule transaction en lecture
 * seule, isolée en {@code REPEATABLE READ} — PostgreSQL y fige un instantané pour toutes les requêtes du parcours.
 */
@Component
public class ChaineJournalAccesLectureAdaptateur implements ChaineJournalAccesLecture {

    private final TeteJournalAccesDepot tetes;
    private final JournalAccesDepot journal;
    private final PorteeLocataire portee;

    public ChaineJournalAccesLectureAdaptateur(TeteJournalAccesDepot tetes, JournalAccesDepot journal, PorteeLocataire portee) {
        this.tetes = tetes;
        this.journal = journal;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public <R> R parcourir(LocataireId locataire, Parcours<R> parcours) {
        portee.appliquer(locataire);
        return parcours.parcourir(new Instantane() {
            @Override
            public Optional<TeteJournalAcces> tete() {
                return tetes.findByLocataireId(locataire.valeur()).map(tete -> new TeteJournalAcces(tete.rang(), tete.empreinte()));
            }

            @Override
            public List<EntreeJournalAccesVue> tranche(long apres, long jusqua) {
                return maillons(locataire.valeur(), apres, jusqua);
            }
        });
    }

    private List<EntreeJournalAccesVue> maillons(UUID locataire, long apres, long jusqua) {
        return journal.findTop100ByLocataireIdAndRangGreaterThanAndRangLessThanEqualOrderByRangAsc(locataire, apres, jusqua).stream()
                .map(AnnuairePersistanceMappeur::vue).toList();
    }
}
