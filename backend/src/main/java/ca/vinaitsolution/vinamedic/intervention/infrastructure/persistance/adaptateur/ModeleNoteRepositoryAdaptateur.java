package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleDejaExistant;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleNoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModelesComplets;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.ModeleNoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.ModeleNoteJpa;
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

/** Modèles de note du tenant (VM-13) : création sous verrou du tenant (borne de 200), modification conditionnelle (ADR 0040). */
@Repository
public class ModeleNoteRepositoryAdaptateur implements ModeleNoteRepository {

    private final ModeleNoteDepot depot;
    private final NotesPersistanceMappeur mappeur;
    private final InterventionRepositoryAdaptateur.Outils outils;

    @PersistenceContext
    private EntityManager entites;

    public ModeleNoteRepositoryAdaptateur(ModeleNoteDepot depot, NotesPersistanceMappeur mappeur,
                                          InterventionRepositoryAdaptateur.Outils outils) {
        this.depot = depot;
        this.mappeur = mappeur;
        this.outils = outils;
    }

    @Override
    @Transactional
    public void ajouter(ModeleNote modele) {
        LocataireId locataire = modele.identite().locataire();
        outils.portee().appliquer(locataire);
        outils.jdbc().sql(NotesSql.VERROU).param("cle", "modeles-notes:" + locataire.valeur()).query(Integer.class).single();
        long modeles = outils.jdbc().sql(NotesSql.MODELES).param("locataire", locataire.valeur()).query(Long.class).single();
        if (modeles >= ModeleNote.MODELES_MAXIMAUX) {
            throw new ModelesComplets();
        }
        try {
            entites.persist(mappeur.modele(modele));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, ModeleDejaExistant::new);
        }
        entites.clear();
    }

    @Override
    @Transactional
    public void enregistrer(ModeleNote modele) {
        LocataireId locataire = modele.identite().locataire();
        outils.portee().appliquer(locataire);
        ModeleNoteJpa.Definition definition = mappeur.definition(modele.definition());
        Revision revision = modele.revision();
        int modifiees = outils.jdbc().sql(NotesSql.MODELE).param("libelles", definition.libelles())
                .param("typeDocument", definition.typeDocument()).param("corps", definition.corps())
                .param("estActif", definition.estActif()).param("version", revision.version().numero())
                .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                .param("le", Timestamp.from(revision.le())).param("locataire", locataire.valeur())
                .param("id", modele.identite().id().valeur()).param("versionLue", modele.versionChargee().numero()).update();
        if (modifiees == 0) {
            throw outils.jdbc().sql(NotesSql.REVISION_MODELE).param("locataire", locataire.valeur())
                    .param("id", modele.identite().id().valeur())
                    .query((ligne, rang) -> InterventionPersistanceMappeur.revision(ligne.getLong(1), ligne.getString(2),
                            Instant.ofEpochMilli(ligne.getLong(3)))).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(ModeleNoteIntrouvable::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ModeleNote> parId(LocataireId locataire, ModeleNoteId id) {
        outils.portee().appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(mappeur::modele);
    }
}
