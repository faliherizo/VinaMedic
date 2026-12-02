package ca.vinaitsolution.vinamedic.decision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.StatistiquesAlertes;
import ca.vinaitsolution.vinamedic.decision.application.vue.CompteAlertesVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Comptes d'alertes par règle et par état (VM-15), en une requête agrégée bornée au tenant. */
@Component
public class StatistiquesAlertesAdaptateur implements StatistiquesAlertes {

    static final String COMPTES = "SELECT r.code, r.libelle_fr, r.libelle_en, a.etat, count(*) AS nombre FROM decision.alerte a "
            + "JOIN decision.regle r ON r.locataire_id = a.locataire_id AND r.id = a.regle_id WHERE a.locataire_id = :locataire "
            + "AND a.nouvelle_du BETWEEN :du AND :au AND (cardinality(CAST(:regles AS varchar[])) = 0 OR r.code = ANY(CAST(:regles AS varchar[]))) "
            + "GROUP BY r.code, r.libelle_fr, r.libelle_en, a.etat ORDER BY r.code, a.etat";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public StatistiquesAlertesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompteAlertesVue> compter(LocataireId locataire, LocalDate du, LocalDate au, Set<String> regles) {
        portee.appliquer(locataire);
        return jdbc.sql(COMPTES).param("locataire", locataire.valeur()).param("du", du).param("au", au)
                .param("regles", regles.toArray(String[]::new))
                .query((ligne, rang) -> new CompteAlertesVue(ligne.getString("code"), libelles(ligne.getString("libelle_fr"),
                        Optional.ofNullable(ligne.getString("libelle_en"))), ligne.getString("etat"), ligne.getLong("nombre"))).list();
    }

    private static Map<String, String> libelles(String francais, Optional<String> anglais) {
        Map<String, String> libelles = new HashMap<>(Map.of("fr-CA", francais));
        anglais.ifPresent(libelle -> libelles.put("en-CA", libelle));
        return libelles;
    }
}
