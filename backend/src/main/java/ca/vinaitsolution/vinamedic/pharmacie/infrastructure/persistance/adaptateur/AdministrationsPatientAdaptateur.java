package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.AdministrationLigneMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.AdministrationSql;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port publié aux modules {@code consommation} et {@code suivi}, lu en SQL : administrations en vigueur et leur agrégat au jour
 * près ; un usager mal formé vaut « aucun ».
 */
@Repository
public class AdministrationsPatientAdaptateur implements AdministrationsPatient {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public AdministrationsPatientAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdministrationPublieeVue> enVigueur(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                                    Pagination pagination) {
        return lire(new Lecture(locataire, patientId, periode.du(), periode.au()), pagination,
                new Requetes(AdministrationSql.TOTAL_EN_VIGUEUR, AdministrationSql.PAGE_EN_VIGUEUR),
                (ligne, rang) -> AdministrationLigneMappeur.publiee(ligne));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConsommationJourVue> parJour(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                             Pagination pagination) {
        return lire(new Lecture(locataire, patientId, periode.du(), periode.au()), pagination,
                new Requetes(AdministrationSql.TOTAL_PAR_JOUR, AdministrationSql.PAGE_PAR_JOUR),
                (ligne, rang) -> AdministrationLigneMappeur.consommation(ligne));
    }

    private <T> Page<T> lire(Lecture lecture, Pagination pagination, Requetes requetes, RowMapper<T> mappeur) {
        Optional<UUID> patient = patient(lecture.patientId());
        if (patient.isEmpty()) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }
        portee.appliquer(lecture.locataire());
        long total = jdbc.sql(requetes.total()).param("locataire", lecture.locataire().valeur()).param("patient", patient.get())
                .param("du", lecture.du()).param("au", lecture.au()).query(Long.class).single();
        List<T> elements = jdbc.sql(requetes.page()).param("locataire", lecture.locataire().valeur())
                .param("patient", patient.get()).param("du", lecture.du()).param("au", lecture.au())
                .param("taille", pagination.taille()).param("decalage", pagination.decalage()).query(mappeur).list();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    private static Optional<UUID> patient(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }

    /** Le tenant, l'usager (texte) et la période lus. */
    private record Lecture(LocataireId locataire, String patientId, LocalDate du, LocalDate au) {
    }

    /** Requête du total et requête de la page. */
    private record Requetes(String total, String page) {
    }
}
