package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.PresencesUnitesSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Présences par unité lues dans la portée du tenant (RLS) ; au plus {@code limite + 1} intervalles. */
@Component
public class PresencesUnitesAdaptateur implements PresencesUnites {

    private static final Pattern UUID_TEXTE = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PresencesUnitesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PresenceUniteVue> presences(LocataireId locataire, Set<String> unites, Periode periode, int limite) {
        String connues = unites.stream().filter(unite -> unite != null && UUID_TEXTE.matcher(unite).matches()).sorted()
                .collect(Collectors.joining(","));
        if (connues.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return jdbc.sql(PresencesUnitesSql.PRESENCES).param("locataire", locataire.valeur()).param("unites", connues)
                .param("debut", periode.debut()).param("fin", periode.fin()).param("limite", Math.max(limite, 0) + 1)
                .query((ligne, rang) -> new PresenceUniteVue(ligne.getObject("sejour_id", UUID.class),
                        ligne.getObject("unite_id", UUID.class), ligne.getTimestamp("debut").toLocalDateTime(),
                        ligne.getTimestamp("fin").toLocalDateTime())).list();
    }
}
