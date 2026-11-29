package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviDejaPrisEnCharge;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.depot.SuiviUsagerDepot;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.SuiviUsagerJpa;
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
import java.util.Set;

/**
 * Suivis d'usager en Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant ; un suivi par usager (clé primaire : une prise
 * en charge concurrente devient {@link SuiviDejaPrisEnCharge}) ; transfert conditionnel sur la version lue (ADR 0040).
 */
@Repository
public class SuiviUsagerRepositoryAdaptateur implements SuiviUsagerRepository {

    private final SuiviUsagerDepot depot;
    private final PorteeLocataire portee;
    private final JdbcClient jdbc;

    @PersistenceContext
    private EntityManager entites;

    public SuiviUsagerRepositoryAdaptateur(SuiviUsagerDepot depot, PorteeLocataire portee, JdbcClient jdbc) {
        this.depot = depot;
        this.portee = portee;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void ajouter(SuiviUsager suivi) {
        portee.appliquer(suivi.locataire());
        try {
            entites.persist(new SuiviUsagerJpa(SuiviPersistanceMappeur.ligne(suivi)));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, SuiviDejaPrisEnCharge::new);
        }
    }

    @Override
    @Transactional
    public void enregistrer(SuiviUsager suivi, VersionAgregat versionLue) {
        portee.appliquer(suivi.locataire());
        Revision revision = suivi.revision();
        int modifiees = jdbc.sql(SuiviEcritureSql.TRANSFERER_SUIVI).param("responsable", suivi.responsable().sujet())
                .param("depuis", Timestamp.from(suivi.depuis())).param("version", revision.version().numero())
                .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                .param("le", Timestamp.from(revision.le())).param("locataire", suivi.locataire().valeur())
                .param("patient", suivi.usager().valeur()).param("versionLue", versionLue.numero()).update();
        if (modifiees == 0) {
            throw jdbc.sql(SuiviEcritureSql.REVISION_SUIVI).param("locataire", suivi.locataire().valeur())
                    .param("patient", suivi.usager().valeur())
                    .query((ligne, rang) -> SuiviPersistanceMappeur.revision(ligne.getLong(1), ligne.getString(2),
                            ligne.getTimestamp(3).toInstant())).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(SuiviIntrouvable::new);
        }
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SuiviUsager> parUsager(LocataireId locataire, UsagerRef usager) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndPatientId(locataire.valeur(), usager.valeur())
                .map(ligne -> SuiviPersistanceMappeur.suivi(ligne.ligne()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SuiviUsager> desUsagers(LocataireId locataire, Set<UsagerRef> usagers) {
        if (usagers.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndPatientIdIn(locataire.valeur(), usagers.stream().map(UsagerRef::valeur).toList()).stream()
                .map(ligne -> SuiviPersistanceMappeur.suivi(ligne.ligne())).toList();
    }
}
