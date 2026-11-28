package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur.MicrobiologieLigneMappeur.LigneSensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur.MicrobiologieLigneMappeur.LigneVersion;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur.MicrobiologieLigneMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.sql.MicrobiologieSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Lecture des antibiogrammes d'un usager en SQL (CQRS, ADR 0003) : quatre requêtes par page quel que soit le nombre d'antibiogrammes
 * (total, page, versions, lignes), sans agrégat.
 */
@Repository
public class AntibiogrammeLectureAdaptateur implements AntibiogrammeLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    /** En-tête lu d'un antibiogramme. */
    private record Entete(UUID id, UUID resultat, String identifiantSource, String numeroIsolat) {
    }

    public AntibiogrammeLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AntibiogrammeVue> duPatient(LocataireId locataire, PatientRef patient, Pagination pagination) {
        portee.appliquer(locataire);
        long total = jdbc.sql(MicrobiologieSql.TOTAL_DU_PATIENT).param("locataire", locataire.valeur())
                .param("patient", patient.valeur()).query(Long.class).single();
        List<Entete> entetes = jdbc.sql(MicrobiologieSql.PAGE_DU_PATIENT).param("locataire", locataire.valeur())
                .param("patient", patient.valeur()).param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> new Entete(ligne.getObject("id", UUID.class), ligne.getObject("resultat_id", UUID.class),
                        ligne.getString("identifiant_source"), ligne.getString("numero_isolat"))).list();
        List<UUID> ids = entetes.stream().map(Entete::id).toList();
        List<LigneVersion> versions = ids.isEmpty() ? List.of() : jdbc.sql(MicrobiologieSql.VERSIONS)
                .param("locataire", locataire.valeur()).param("ids", ids)
                .query((ligne, rang) -> MicrobiologieLigneMappeur.version(ligne)).list();
        List<LigneSensibilite> sensibilites = ids.isEmpty() ? List.of() : jdbc.sql(MicrobiologieSql.SENSIBILITES)
                .param("locataire", locataire.valeur()).param("ids", ids)
                .query((ligne, rang) -> MicrobiologieLigneMappeur.sensibilite(ligne)).list();
        return new Page<>(entetes.stream().map(entete -> new AntibiogrammeVue(entete.id(), entete.resultat(),
                entete.identifiantSource(), entete.numeroIsolat(), versions.stream()
                .filter(version -> version.antibiogramme().equals(entete.id()))
                .map(version -> version.vue(MicrobiologieLigneMappeur.de(sensibilites, entete.id(), version.numero()))).toList()))
                .toList(), pagination.page(), pagination.taille(), total);
    }
}
