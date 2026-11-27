package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresReadmission;
import ca.vinaitsolution.vinamedic.parcours.application.port.MesureReadmissions;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur.ReadmissionMappeur;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.ReadmissionsSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Réadmissions sur PostgreSQL (ST-18) : requêtes paramétrées dans la portée du tenant (RLS). */
@Repository
public class MesureReadmissionsAdaptateur implements MesureReadmissions {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public MesureReadmissionsAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public long sejoursIndex(LocataireId locataire, CriteresReadmission criteres) {
        portee.appliquer(locataire);
        return jdbc.sql(ReadmissionsSql.DENOMBREMENT_INDEX).params(parametres(locataire, criteres)).query(Long.class).single();
    }

    @Override
    @Transactional(readOnly = true)
    public long readmissions(LocataireId locataire, CriteresReadmission criteres) {
        portee.appliquer(locataire);
        return jdbc.sql(ReadmissionsSql.DENOMBREMENT_READMISSIONS).params(parametres(locataire, criteres)).query(Long.class).single();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReadmissionVue> detail(LocataireId locataire, CriteresReadmission criteres) {
        portee.appliquer(locataire);
        Map<String, Object> parametres = parametres(locataire, criteres);
        long total = jdbc.sql(ReadmissionsSql.DENOMBREMENT_READMISSIONS).params(parametres).query(Long.class).single();
        parametres.put("limite", criteres.pagination().taille());
        parametres.put("decalage", criteres.pagination().decalage());
        List<ReadmissionVue> lignes = jdbc.sql(ReadmissionsSql.DETAIL).params(parametres)
                .query((ligne, rang) -> ReadmissionMappeur.readmission(ligne)).list();
        return new Page<>(lignes, criteres.pagination().page(), criteres.pagination().taille(), total);
    }

    private static Map<String, Object> parametres(LocataireId locataire, CriteresReadmission criteres) {
        Map<String, Object> parametres = new HashMap<>();
        parametres.put("locataire", locataire.valeur());
        parametres.put("installation", criteres.installation());
        parametres.put("debut", criteres.debut().atStartOfDay());
        parametres.put("fin", criteres.fin().plusDays(1).atStartOfDay());
        parametres.put("delai", criteres.delaiJours());
        return parametres;
    }
}
