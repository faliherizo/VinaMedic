package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.CatalogueDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmacieLigneMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.CatalogueDddSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Port publié à {@code consommation} : référentiel entier en deux lectures, DDD rattachées en mémoire (aucun N+1). */
@Repository
public class CatalogueDddAdaptateur implements CatalogueDdd {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public CatalogueDddAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogueDddVue antimicrobiens(LocataireId locataire) {
        portee.appliquer(locataire);
        List<AntimicrobienPublieVue> molecules = jdbc.sql(CatalogueDddSql.ANTIMICROBIENS).param("locataire", locataire.valeur())
                .param("limite", MAXIMUM + 1).query((ligne, rang) -> PharmacieLigneMappeur.antimicrobien(ligne)).list();
        Map<UUID, List<DddVue>> ddd = new HashMap<>();
        jdbc.sql(CatalogueDddSql.DDD).param("locataire", locataire.valeur()).query(ligne -> {
            ddd.computeIfAbsent(ligne.getObject("antimicrobien_id", UUID.class), id -> new ArrayList<>())
                    .add(PharmacieLigneMappeur.ddd(ligne));
        });
        return new CatalogueDddVue(molecules.stream().limit(MAXIMUM).map(molecule -> new AntimicrobienDddVue(molecule.code(),
                molecule.abreviation(), molecule.libelles(), molecule.codeAtc(), molecule.classeAtc(),
                ddd.getOrDefault(molecule.id(), List.of()))).toList(), molecules.size() > MAXIMUM);
    }
}
