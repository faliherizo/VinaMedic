package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.EntreeIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListePleine;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.UsagerDejaInscrit;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.depot.EntreeListeDepot;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.EntreeListeJpa;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.mappeur.SuiviPersistanceMappeur;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.sql.SuiviEcritureSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

/**
 * Entrées des listes en Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant ; une entrée par liste × usager (clé
 * primaire : un doublon devient {@link UsagerDejaInscrit}) ; modification conditionnelle sur la version lue (ADR 0040).
 */
@Repository
public class EntreeListeRepositoryAdaptateur implements EntreeListeRepository {

    private final EntreeListeDepot depot;
    private final PorteeLocataire portee;
    private final JdbcClient jdbc;

    @PersistenceContext
    private EntityManager entites;

    public EntreeListeRepositoryAdaptateur(EntreeListeDepot depot, PorteeLocataire portee, JdbcClient jdbc) {
        this.depot = depot;
        this.portee = portee;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void ajouter(EntreeListe entree) {
        portee.appliquer(entree.locataire());
        jdbc.sql(SuiviEcritureSql.VERROU_LISTE).param("locataire", entree.locataire().valeur())
                .param("id", entree.cle().liste().valeur()).query().listOfRows();
        if (depot.countByLocataireIdAndListeId(entree.locataire().valeur(), entree.cle().liste().valeur()) >= EntreeListe.MAXIMUM_PAR_LISTE) {
            throw new ListePleine();
        }
        try {
            entites.persist(new EntreeListeJpa(SuiviPersistanceMappeur.ligne(entree)));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, UsagerDejaInscrit::new);
        }
    }

    @Override
    @Transactional
    public void enregistrer(EntreeListe entree, VersionAgregat versionLue) {
        EntreeListe.Cle cle = entree.cle();
        portee.appliquer(cle.locataire());
        Revision revision = entree.revision();
        int modifiees = jdbc.sql(SuiviEcritureSql.MODIFIER_ENTREE).param("estRetiree", entree.estRetiree())
                .param("annotation", entree.annotation().map(Annotation::texte).orElse(null), Types.VARCHAR)
                .param("version", revision.version().numero())
                .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                .param("le", Timestamp.from(revision.le())).param("locataire", cle.locataire().valeur())
                .param("liste", cle.liste().valeur()).param("patient", cle.usager().valeur())
                .param("versionLue", versionLue.numero()).update();
        if (modifiees == 0) {
            throw jdbc.sql(SuiviEcritureSql.REVISION_ENTREE).param("locataire", cle.locataire().valeur())
                    .param("liste", cle.liste().valeur()).param("patient", cle.usager().valeur())
                    .query((ligne, rang) -> SuiviPersistanceMappeur.revision(ligne.getLong(1), ligne.getString(2),
                            ligne.getTimestamp(3).toInstant())).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(EntreeIntrouvable::new);
        }
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EntreeListe> parCle(EntreeListe.Cle cle) {
        portee.appliquer(cle.locataire());
        return depot.findByLocataireIdAndListeIdAndPatientId(cle.locataire().valeur(), cle.liste().valeur(), cle.usager().valeur())
                .map(ligne -> SuiviPersistanceMappeur.entree(ligne.ligne()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EntreeListe> deLaListe(LocataireId locataire, ListeTravailId liste) {
        portee.appliquer(locataire);
        return depot.findFirst500ByLocataireIdAndListeIdOrderByCreeLeAscPatientIdAsc(locataire.valeur(), liste.valeur()).stream()
                .map(ligne -> SuiviPersistanceMappeur.entree(ligne.ligne())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long nombre(LocataireId locataire, ListeTravailId liste) {
        portee.appliquer(locataire);
        return depot.countByLocataireIdAndListeId(locataire.valeur(), liste.valeur());
    }
}
