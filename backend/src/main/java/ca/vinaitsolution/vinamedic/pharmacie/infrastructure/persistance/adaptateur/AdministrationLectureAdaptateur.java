package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.AdministrationLigneMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.AdministrationSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Lecture de l'écran en SQL : deux requêtes par page (page et total), aucun agrégat reconstitué. */
@Repository
public class AdministrationLectureAdaptateur implements AdministrationLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public AdministrationLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdministrationVue> duPatient(LocataireId locataire, PatientRef patient, PeriodeJours periode,
                                             Pagination pagination) {
        portee.appliquer(locataire);
        long total = jdbc.sql(AdministrationSql.TOTAL_DU_PATIENT).param("locataire", locataire.valeur())
                .param("patient", patient.valeur()).param("du", periode.premierJour()).param("au", periode.dernierJour())
                .query(Long.class).single();
        List<AdministrationVue> elements = jdbc.sql(AdministrationSql.PAGE_DU_PATIENT).param("locataire", locataire.valeur())
                .param("patient", patient.valeur()).param("du", periode.premierJour()).param("au", periode.dernierJour())
                .param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> AdministrationLigneMappeur.administration(ligne)).list();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }
}
