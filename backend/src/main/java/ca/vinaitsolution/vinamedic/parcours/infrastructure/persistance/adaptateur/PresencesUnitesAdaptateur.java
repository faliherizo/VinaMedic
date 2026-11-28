package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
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

/** Présences par unité lues dans la portée du tenant (RLS) : une ligne de plus que la limite est lue pour signaler le dépassement. */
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
    public LotPresencesVue presences(LocataireId locataire, Perimetre perimetre, Periode periode, int limite) {
        String connues = perimetre.unites().map(PresencesUnitesAdaptateur::connues).orElse("");
        if (perimetre.unites().isPresent() && connues.isEmpty()) {
            return new LotPresencesVue(List.of(), false);
        }
        int borne = Math.max(limite, 0);
        portee.appliquer(locataire);
        List<PresenceUniteVue> lues = jdbc.sql(PresencesUnitesSql.PRESENCES).param("locataire", locataire.valeur())
                .param("toutes", perimetre.unites().isEmpty()).param("unites", connues).param("debut", periode.debut())
                .param("fin", periode.fin()).param("limite", borne + 1)
                .query((ligne, rang) -> new PresenceUniteVue(ligne.getObject("sejour_id", UUID.class),
                        ligne.getObject("patient_id", UUID.class), ligne.getObject("installation_id", UUID.class),
                        ligne.getObject("unite_id", UUID.class), ligne.getTimestamp("debut").toLocalDateTime(),
                        ligne.getTimestamp("fin").toLocalDateTime())).list();
        return new LotPresencesVue(lues.stream().limit(borne).toList(), lues.size() > borne);
    }

    private static String connues(Set<String> unites) {
        return unites.stream().filter(unite -> unite != null && UUID_TEXTE.matcher(unite).matches()).sorted()
                .collect(Collectors.joining(","));
    }
}
