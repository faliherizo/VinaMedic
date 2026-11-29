package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTravailIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListesTropNombreuses;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.NomListeDejaUtilise;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.depot.ListeTravailDepot;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.ListeTravailJpa;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.mappeur.SuiviPersistanceMappeur;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.sql.SuiviEcritureSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;

/**
 * Listes de travail en Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. Le renommage est une écriture conditionnelle
 * sur la version lue (ADR 0040) : 0 ligne ⇒ la révision courante est relue et nomme son auteur, ou 404 si la liste n'existe pas ;
 * un nom déjà pris (contrainte d'unicité) ⇒ 409 métier.
 */
@Repository
public class ListeTravailRepositoryAdaptateur implements ListeTravailRepository {

    private final ListeTravailDepot depot;
    private final PorteeLocataire portee;
    private final JdbcClient jdbc;

    @PersistenceContext
    private EntityManager entites;

    public ListeTravailRepositoryAdaptateur(ListeTravailDepot depot, PorteeLocataire portee, JdbcClient jdbc) {
        this.depot = depot;
        this.portee = portee;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void ajouter(ListeTravail liste) {
        portee.appliquer(liste.locataire());
        jdbc.sql(SuiviEcritureSql.VERROU_LISTES_DU_TENANT).param("cle", "suivi.listes:" + liste.locataire().valeur()).query().singleRow();
        if (depot.countByLocataireId(liste.locataire().valeur()) >= ListeTravail.MAXIMUM_PAR_TENANT) {
            throw new ListesTropNombreuses();
        }
        try {
            entites.persist(new ListeTravailJpa(SuiviPersistanceMappeur.ligne(liste)));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomListeDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void enregistrer(ListeTravail liste, VersionAgregat versionLue) {
        portee.appliquer(liste.locataire());
        Revision revision = liste.revision();
        int modifiees;
        try {
            modifiees = jdbc.sql(SuiviEcritureSql.RENOMMER_LISTE).param("nom", liste.nom().valeur())
                    .param("version", revision.version().numero())
                    .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                    .param("le", Timestamp.from(revision.le())).param("locataire", liste.locataire().valeur())
                    .param("id", liste.id().valeur()).param("versionLue", versionLue.numero()).update();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomListeDejaUtilise::new);
        }
        if (modifiees == 0) {
            throw jdbc.sql(SuiviEcritureSql.REVISION_LISTE).param("locataire", liste.locataire().valeur()).param("id", liste.id().valeur())
                    .query((ligne, rang) -> SuiviPersistanceMappeur.revision(ligne.getLong(1), ligne.getString(2),
                            ligne.getTimestamp(3).toInstant())).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(ListeTravailIntrouvable::new);
        }
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ListeTravail> parId(LocataireId locataire, ListeTravailId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(ligne -> SuiviPersistanceMappeur.liste(ligne.ligne()));
    }

    @Override
    @Transactional(readOnly = true)
    public long nombre(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.countByLocataireId(locataire.valeur());
    }
}
