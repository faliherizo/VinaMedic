package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.ResumesAlertes;
import ca.vinaitsolution.vinamedic.decision.application.vue.ResumeAlertesVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Résumés des alertes ouvertes par usager (VM-09) : une requête groupée sur l'index des alertes ouvertes ; la priorité la plus haute
 * est le plus petit rang (code départagé par ordre alphabétique). Identifiants validés avant d'entrer dans le tableau SQL.
 */
@Component
public class ResumesAlertesAdaptateur implements ResumesAlertes {

    static final String RESUMES = """
            SELECT a.patient_id, count(*) AS ouvertes,
                   count(*) FILTER (WHERE a.etat = 'NOUVELLE' AND a.nouvelle_du = :jour) AS nouvelles,
                   min(a.priorite_rang) AS rang,
                   (array_agg(a.priorite_code ORDER BY a.priorite_rang, a.priorite_code))[1] AS code
            FROM decision.alerte a
            WHERE a.locataire_id = :locataire AND a.etat IN ('NOUVELLE', 'VUE', 'REPORTEE')
              AND a.patient_id = ANY(string_to_array(:patients, ',')::uuid[])
            GROUP BY a.patient_id""";

    private static final Pattern FORME_UUID = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ResumesAlertesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ResumeAlertesVue> ouvertes(LocataireId locataire, Set<String> patients, LocalDate jour) {
        if (patients.size() > BORNE) {
            throw new IllegalArgumentException("trop d'usagers");
        }
        String valides = patients.stream().filter(texte -> texte != null && FORME_UUID.matcher(texte).matches()).sorted()
                .collect(Collectors.joining(","));
        if (valides.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<UUID, ResumeAlertesVue> resumes = new HashMap<>();
        jdbc.sql(RESUMES).param("locataire", locataire.valeur()).param("patients", valides).param("jour", jour)
                .query(ligne -> {
                    resumes.put(ligne.getObject("patient_id", UUID.class), new ResumeAlertesVue(ligne.getInt("ouvertes"),
                            ligne.getInt("nouvelles"), ligne.getString("code"), ligne.getInt("rang")));
                });
        return Map.copyOf(resumes);
    }
}
