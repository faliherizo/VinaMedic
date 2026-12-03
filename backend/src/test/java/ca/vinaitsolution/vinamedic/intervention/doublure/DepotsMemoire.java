package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresDepots;
import ca.vinaitsolution.vinamedic.intervention.application.port.DepotNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Boîte d'envoi des dépôts en mémoire (VM-13c) ; même contrat que l'adaptateur JPA (DepotsContrat). */
public class DepotsMemoire implements DepotNoteRepository, DepotNoteLecture {

    private final List<DepotNote> depots = new ArrayList<>();

    @Override
    public void ajouter(DepotNote depot) {
        depots.add(copie(depot));
    }

    @Override
    public void mettreAJour(DepotNote depot) {
        int rang = rang(depot.identite().locataire(), depot.identite().id());
        depots.set(rang, copie(depot));
    }

    @Override
    public DepotNote charger(LocataireId locataire, DepotId id) {
        return copie(depots.get(rang(locataire, id)));
    }

    @Override
    public Optional<DepotNote> dernier(LocataireId locataire, NoteId note) {
        return duTenant(locataire).filter(depot -> depot.identite().note().equals(note))
                .max(Comparator.comparingInt(depot -> depot.identite().versions().deposee())).map(DepotsMemoire::copie);
    }

    @Override
    public List<DepotNote> aEnvoyer(LocataireId locataire, int limite) {
        return parAnciennete(duTenant(locataire).filter(depot -> depot.suivi().statut() == StatutDepotDossier.EN_ATTENTE
                && depot.identite().strategie() == StrategieDepotDossier.HL7_MDM)).limit(limite).map(DepotsMemoire::copie).toList();
    }

    @Override
    public Page<DepotVue> lister(LocataireId locataire, CriteresDepots criteres, Pagination pagination) {
        List<DepotNote> retenus = parAnciennete(duTenant(locataire)
                .filter(depot -> criteres.statut().map(statut -> statut == depot.suivi().statut()).orElse(true))
                .filter(depot -> criteres.strategie().map(strategie -> strategie == depot.identite().strategie()).orElse(true))).toList();
        return new Page<>(retenus.stream().skip(pagination.decalage()).limit(pagination.taille()).map(DepotsMemoire::vue).toList(),
                pagination.page(), pagination.taille(), retenus.size());
    }

    @Override
    public List<DepotVue> parNote(LocataireId locataire, NoteId note) {
        return duTenant(locataire).filter(depot -> depot.identite().note().equals(note))
                .sorted(Comparator.comparingInt(depot -> depot.identite().versions().deposee())).map(DepotsMemoire::vue).toList();
    }

    private Stream<DepotNote> duTenant(LocataireId locataire) {
        return depots.stream().filter(depot -> depot.identite().locataire().equals(locataire));
    }

    private static Stream<DepotNote> parAnciennete(Stream<DepotNote> depots) {
        return depots.sorted(Comparator.comparing((DepotNote depot) -> depot.identite().cree())
                .thenComparing(depot -> depot.identite().id().valeur()));
    }

    private int rang(LocataireId locataire, DepotId id) {
        for (int rang = 0; rang < depots.size(); rang++) {
            DepotNote.Identite identite = depots.get(rang).identite();
            if (identite.locataire().equals(locataire) && identite.id().equals(id)) {
                return rang;
            }
        }
        throw new DepotIntrouvable();
    }

    private static DepotNote copie(DepotNote depot) {
        return new DepotNote(depot.identite(), depot.suivi());
    }

    private static DepotVue vue(DepotNote depot) {
        DepotNote.Identite identite = depot.identite();
        DepotNote.Suivi suivi = depot.suivi();
        return new DepotVue(identite.id().valeur(), identite.note().valeur(), identite.versions().deposee(), identite.versions().remplacee(),
                identite.strategie().name(), new DepotVue.Etat(suivi.statut().name(), suivi.tentatives(), suivi.motif(), identite.cree(),
                suivi.traite()));
    }
}
