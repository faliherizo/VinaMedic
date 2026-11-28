package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresPerimetreCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeCumuleLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.CompteurCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.sql.AntibiogrammeCumuleSql;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Antibiogramme cumulé en SQL (CQRS, ADR 0003 ; calcul à la lecture, ADR 0046) : une requête paramétrée quel que soit le volume,
 * dans la portée du tenant (RLS). Les listes sont des UUID et des horodatages typés, jamais du texte saisi.
 */
@Repository
public class AntibiogrammeCumuleLectureAdaptateur implements AntibiogrammeCumuleLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public AntibiogrammeCumuleLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompteurCumulVue> compter(LocataireId locataire, CriteresPerimetreCumul perimetre) {
        portee.appliquer(locataire);
        List<PresenceUniteVue> presences = perimetre.presences().orElse(List.of());
        return jdbc.sql(AntibiogrammeCumuleSql.COMPTEURS).param("locataire", locataire.valeur())
                .param("debut", perimetre.periode().debut()).param("fin", perimetre.periode().fin())
                .param("installations", texte(perimetre.installations())).param("specimens", texte(perimetre.typesSpecimen()))
                .param("organismes", texte(perimetre.organismes())).param("exclus", texte(perimetre.specimensExclus()))
                .param("parUnite", perimetre.presences().isPresent())
                .param("sejours", joindre(presences, presence -> presence.sejourId().toString()))
                .param("debuts", joindre(presences, presence -> presence.debut().toString()))
                .param("fins", joindre(presences, presence -> presence.fin().toString()))
                .query((ligne, rang) -> new CompteurCumulVue(ligne.getObject("organisme_id", UUID.class), ligne.getInt("isolats"),
                        ligne.getString("antimicrobien_code"), ligne.getInt("sensibles"), ligne.getInt("intermediaires"),
                        ligne.getInt("resistants"))).list();
    }

    private static String texte(Collection<UUID> valeurs) {
        return valeurs.stream().map(UUID::toString).sorted().collect(Collectors.joining(","));
    }

    private static String joindre(List<PresenceUniteVue> presences, Function<PresenceUniteVue, String> valeur) {
        return presences.stream().map(valeur).collect(Collectors.joining(","));
    }
}
