package ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportExistant;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModelesRapportComplets;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.depot.ModeleRapportDepot;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.jpa.ModeleRapportJpa;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.mappeur.ModeleRapportPersistanceMappeur;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.sql.ModeleRapportSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Optional;

/** Modèles de rapport (VM-15) : création sous verrou du tenant (borne de 200), modification conditionnelle (ADR 0040). */
@Repository
public class ModeleRapportRepositoryAdaptateur implements ModeleRapportRepository {

    private final ModeleRapportDepot depot;
    private final ModeleRapportPersistanceMappeur mappeur;
    private final Outils outils;

    @PersistenceContext
    private EntityManager entites;

    /** Portée du tenant et SQL. */
    public record Outils(PorteeLocataire portee, JdbcClient jdbc) {
    }

    public ModeleRapportRepositoryAdaptateur(ModeleRapportDepot depot, ModeleRapportPersistanceMappeur mappeur, Outils outils) {
        this.depot = depot;
        this.mappeur = mappeur;
        this.outils = outils;
    }

    @Override
    @Transactional
    public void ajouter(ModeleRapport modele) {
        LocataireId locataire = modele.identite().locataire();
        outils.portee().appliquer(locataire);
        outils.jdbc().sql(ModeleRapportSql.VERROU).param("cle", "modeles-rapport:" + locataire.valeur()).query(Integer.class).single();
        if (outils.jdbc().sql(ModeleRapportSql.NOMBRE).param("locataire", locataire.valeur()).query(Long.class).single()
                >= ModeleRapport.MODELES_MAXIMAUX) {
            throw new ModelesRapportComplets();
        }
        try {
            entites.persist(mappeur.jpa(modele));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, ModeleRapportExistant::new);
        }
        entites.clear();
    }

    @Override
    @Transactional
    public void enregistrer(ModeleRapport modele) {
        LocataireId locataire = modele.identite().locataire();
        outils.portee().appliquer(locataire);
        ModeleRapportJpa.Contenu contenu = mappeur.contenu(modele.definition());
        Revision revision = modele.revision();
        int modifiees = outils.jdbc().sql(ModeleRapportSql.MODIFIER).param("libelles", contenu.libelles()).param("type", contenu.type())
                .param("criteres", contenu.criteres()).param("version", revision.version().numero())
                .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                .param("le", Timestamp.from(revision.le())).param("locataire", locataire.valeur())
                .param("id", modele.identite().id().valeur()).param("versionLue", modele.versionChargee().numero()).update();
        if (modifiees == 0) {
            throw outils.jdbc().sql(ModeleRapportSql.REVISION).param("locataire", locataire.valeur()).param("id", modele.identite().id().valeur())
                    .query((ligne, rang) -> ModeleRapportPersistanceMappeur.revision(ligne.getLong(1), ligne.getString(2),
                            Instant.ofEpochMilli(ligne.getLong(3)))).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(ModeleRapportIntrouvable::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ModeleRapport> parId(LocataireId locataire, ModeleRapportId id) {
        outils.portee().appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(mappeur::modele);
    }
}
