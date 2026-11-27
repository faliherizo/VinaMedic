package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmacieLigneMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.PharmacieSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Port publié aux modules {@code consommation} et {@code decision}, lu en SQL (une requête indexée par question, sans agrégat) ;
 * un code ou une voie mal formés valent « inconnu ».
 */
@Repository
public class ReferentielAntimicrobiensAdaptateur implements ReferentielAntimicrobiens {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ReferentielAntimicrobiensAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AntimicrobienPublieVue> parCode(LocataireId locataire, String code) {
        if (!CodeAntimicrobien.estValide(code)) {
            return Optional.empty();
        }
        portee.appliquer(locataire);
        return jdbc.sql(PharmacieSql.PAR_CODE).param("locataire", locataire.valeur()).param("code", code)
                .query((ligne, rang) -> PharmacieLigneMappeur.antimicrobien(ligne)).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DddVue> dddEnVigueur(LocataireId locataire, String code, String voie, LocalDate jour) {
        if (!CodeAntimicrobien.estValide(code) || !VoieAdministration.estValide(voie)) {
            return Optional.empty();
        }
        portee.appliquer(locataire);
        return jdbc.sql(PharmacieSql.DDD_EN_VIGUEUR).param("locataire", locataire.valeur()).param("code", code)
                .param("voie", voie).param("jour", jour).query((ligne, rang) -> PharmacieLigneMappeur.ddd(ligne)).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estSousSurveillance(LocataireId locataire, String code, LocalDate jour) {
        if (!CodeAntimicrobien.estValide(code)) {
            return false;
        }
        portee.appliquer(locataire);
        return jdbc.sql(PharmacieSql.SOUS_SURVEILLANCE).param("locataire", locataire.valeur()).param("code", code)
                .param("jour", jour).query(Boolean.class).single();
    }
}
