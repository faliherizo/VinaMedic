package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmacieLigneMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.PharmacieSql;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Lecture du référentiel en SQL (CQRS, ADR 0003) : quatre requêtes par page quel que soit le nombre d'antimicrobiens (total, page,
 * DDD, périodes), l'état à la date de référence calculé par la base, sans agrégat ; la version accompagne chaque antimicrobien.
 */
@Repository
public class AntimicrobienLectureAdaptateur implements AntimicrobienLecture {

    private static final RowMapper<Ligne> LIGNE = (ligne, rang) -> new Ligne(PharmacieLigneMappeur.antimicrobien(ligne),
            ligne.getBoolean("sous_surveillance"), ligne.getLong("version"));

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    /** Ligne lue : l'antimicrobien, son état de surveillance à la date de référence et sa version. */
    private record Ligne(AntimicrobienPublieVue antimicrobien, boolean estSousSurveillance, long version) {
    }

    /** DDD d'un antimicrobien lu, marquée si elle est en vigueur à la date de référence. */
    private record LigneDdd(UUID antimicrobien, DddVue ddd, boolean estEnVigueur) {
    }

    /** Période de surveillance d'un antimicrobien lu. */
    private record LignePeriode(UUID antimicrobien, PeriodeSurveillanceVue periode) {
    }

    public AntimicrobienLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AntimicrobienVue> lister(LocataireId locataire, LocalDate reference, Pagination pagination) {
        portee.appliquer(locataire);
        long total = jdbc.sql(PharmacieSql.TOTAL).param("locataire", locataire.valeur()).query(Long.class).single();
        List<Ligne> lignes = jdbc.sql(PharmacieSql.PAGE).param("locataire", locataire.valeur()).param("reference", reference)
                .param("taille", pagination.taille()).param("decalage", pagination.decalage()).query(LIGNE).list();
        return new Page<>(vues(locataire, reference, lignes), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AntimicrobienVue> lire(LocataireId locataire, AntimicrobienId id, LocalDate reference) {
        portee.appliquer(locataire);
        List<Ligne> lignes = jdbc.sql(PharmacieSql.UN).param("locataire", locataire.valeur()).param("reference", reference)
                .param("id", id.valeur()).query(LIGNE).list();
        return vues(locataire, reference, lignes).stream().findFirst();
    }

    private List<AntimicrobienVue> vues(LocataireId locataire, LocalDate reference, List<Ligne> lignes) {
        List<UUID> ids = lignes.stream().map(ligne -> ligne.antimicrobien().id()).toList();
        Map<UUID, List<LigneDdd>> ddd = ids.isEmpty() ? Map.of() : ddd(locataire, reference, ids);
        Map<UUID, List<LignePeriode>> periodes = ids.isEmpty() ? Map.of() : periodes(locataire, ids);
        return lignes.stream().map(ligne -> vue(ligne, ddd.getOrDefault(ligne.antimicrobien().id(), List.of()),
                periodes.getOrDefault(ligne.antimicrobien().id(), List.of()))).toList();
    }

    private Map<UUID, List<LigneDdd>> ddd(LocataireId locataire, LocalDate reference, List<UUID> ids) {
        return jdbc.sql(PharmacieSql.DDD_DE_LA_PAGE).param("locataire", locataire.valeur()).param("reference", reference)
                .param("ids", ids).query((ligne, rang) -> new LigneDdd(ligne.getObject("antimicrobien_id", UUID.class),
                        PharmacieLigneMappeur.ddd(ligne), ligne.getBoolean("en_vigueur")))
                .list().stream().collect(Collectors.groupingBy(LigneDdd::antimicrobien));
    }

    private Map<UUID, List<LignePeriode>> periodes(LocataireId locataire, List<UUID> ids) {
        return jdbc.sql(PharmacieSql.PERIODES_DE_LA_PAGE).param("locataire", locataire.valeur()).param("ids", ids)
                .query((ligne, rang) -> new LignePeriode(ligne.getObject("antimicrobien_id", UUID.class),
                        PharmacieLigneMappeur.periode(ligne)))
                .list().stream().collect(Collectors.groupingBy(LignePeriode::antimicrobien));
    }

    private static AntimicrobienVue vue(Ligne ligne, List<LigneDdd> ddd, List<LignePeriode> periodes) {
        AntimicrobienPublieVue antimicrobien = ligne.antimicrobien();
        return new AntimicrobienVue(antimicrobien.id(), antimicrobien.code(), antimicrobien.libelles(), antimicrobien.abreviation(),
                antimicrobien.codeAtc(), antimicrobien.classeAtc(), new AntimicrobienVue.Etat(ligne.estSousSurveillance(),
                ddd.stream().filter(LigneDdd::estEnVigueur).map(LigneDdd::ddd).toList(),
                ddd.stream().map(LigneDdd::ddd).toList(), periodes.stream().map(LignePeriode::periode).toList()), ligne.version());
    }
}
