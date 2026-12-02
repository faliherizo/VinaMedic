package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.LotEvenementsVue;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.sql.EvenementsSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Événements positifs en SQL (justification dans {@link EvenementsSql}) : une ligne de plus que la limite est lue pour marquer le lot
 * dépassé plutôt que le tronquer.
 */
@Repository
public class LectureEvenementsAdaptateur implements LectureEvenements {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public LectureEvenementsAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public LotEvenementsVue lire(LocataireId locataire, Fenetre fenetre, Set<UUID> analyses, int limite) {
        portee.appliquer(locataire);
        List<LotEvenementsVue.Evenement> lus = jdbc.sql(EvenementsSql.EVENEMENTS).param("locataire", locataire.valeur())
                .param("debut", fenetre.debut()).param("fin", fenetre.fin()).param("analyses", analyses.stream().map(UUID::toString).collect(Collectors.joining(",")))
                .param("limite", limite + 1)
                .query((ligne, rang) -> new LotEvenementsVue.Evenement(ligne.getObject("patient_id", UUID.class),
                        Optional.ofNullable(ligne.getObject("sejour_id", UUID.class)), ligne.getObject("analyse_id", UUID.class),
                        ligne.getTimestamp("preleve_le").toLocalDateTime())).list();
        return lus.size() > limite ? new LotEvenementsVue(lus.subList(0, limite), true) : new LotEvenementsVue(lus, false);
    }
}
