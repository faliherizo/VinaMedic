package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NotesCompletes;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.NoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.SignatureNoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.VersionNoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur.InterventionPersistanceMappeur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur.NotesPersistanceMappeur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.sql.NotesSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Optional;

/**
 * Notes évolutives (VM-13) : création sous verrou de l'intervention (borne de 20), révision conditionnelle (ADR 0040), versions et
 * signatures insérées seulement (ajout seul, ADR 0054).
 */
@Repository
public class NoteRepositoryAdaptateur implements NoteRepository {

    private final Depots depots;
    private final InterventionRepositoryAdaptateur.Outils outils;

    @PersistenceContext
    private EntityManager entites;

    /** Notes, versions et signatures. */
    public record Depots(NoteDepot notes, VersionNoteDepot versions, SignatureNoteDepot signatures) {
    }

    public NoteRepositoryAdaptateur(Depots depots, InterventionRepositoryAdaptateur.Outils outils) {
        this.depots = depots;
        this.outils = outils;
    }

    @Override
    @Transactional
    public void ajouter(NoteEvolutive note) {
        LocataireId locataire = note.identite().locataire();
        outils.portee().appliquer(locataire);
        outils.jdbc().sql(NotesSql.VERROU).param("cle", "notes:" + note.identite().intervention().valeur()).query(Integer.class).single();
        long notes = outils.jdbc().sql(NotesSql.NOTES).param("locataire", locataire.valeur())
                .param("intervention", note.identite().intervention().valeur()).query(Long.class).single();
        if (notes >= NoteEvolutive.NOTES_PAR_INTERVENTION) {
            throw new NotesCompletes();
        }
        entites.persist(NotesPersistanceMappeur.note(note));
        ajouterHistorique(note);
    }

    @Override
    @Transactional
    public void enregistrer(NoteEvolutive note) {
        LocataireId locataire = note.identite().locataire();
        outils.portee().appliquer(locataire);
        Revision revision = note.revision();
        int modifiees = outils.jdbc().sql(NotesSql.NOTE).param("versions", note.versions().size())
                .param("version", revision.version().numero())
                .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                .param("le", Timestamp.from(revision.le())).param("locataire", locataire.valeur())
                .param("id", note.identite().id().valeur()).param("versionLue", note.versionChargee().numero()).update();
        if (modifiees == 0) {
            throw outils.jdbc().sql(NotesSql.REVISION_NOTE).param("locataire", locataire.valeur())
                    .param("id", note.identite().id().valeur())
                    .query((ligne, rang) -> InterventionPersistanceMappeur.revision(ligne.getLong(1), ligne.getString(2),
                            Instant.ofEpochMilli(ligne.getLong(3)))).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(NoteIntrouvable::new);
        }
        ajouterHistorique(note);
    }

    private void ajouterHistorique(NoteEvolutive note) {
        NoteEvolutive.Historique ajouts = note.ajouts();
        ajouts.versions().forEach(version -> entites.persist(NotesPersistanceMappeur.version(note, version)));
        entites.flush();
        ajouts.signatures().forEach(signature -> entites.persist(NotesPersistanceMappeur.signature(note, signature)));
        entites.flush();
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NoteEvolutive> parId(LocataireId locataire, NoteId id) {
        outils.portee().appliquer(locataire);
        return depots.notes().findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(note -> NotesPersistanceMappeur.note(note,
                depots.versions().findByLocataireIdAndNoteIdOrderByNoAsc(locataire.valeur(), id.valeur()),
                depots.signatures().findByLocataireIdAndNoteIdOrderByVersionNoAsc(locataire.valeur(), id.valeur())));
    }
}
