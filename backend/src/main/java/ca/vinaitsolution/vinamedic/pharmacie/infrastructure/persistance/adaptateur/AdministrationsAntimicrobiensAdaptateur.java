package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPopulationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.AdministrationsPopulationSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié à {@code consommation}, lu en SQL : une requête indexée par lot, limite + 1 lignes pour savoir si la limite est
 * dépassée ; un code ou un usager mal formé vaut « aucun ».
 */
@Repository
public class AdministrationsAntimicrobiensAdaptateur implements AdministrationsAntimicrobiens {

    private static final LotAdministrationsVue VIDE = new LotAdministrationsVue(List.of(), false);

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public AdministrationsAntimicrobiensAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public LotAdministrationsVue enVigueur(LocataireId locataire, PeriodeAdministrationsVue periode, Set<String> codes,
                                           int limite) {
        List<String> valides = codes.stream().filter(CodeAntimicrobien::estValide).sorted().toList();
        if (!codes.isEmpty() && valides.isEmpty()) {
            return VIDE;
        }
        portee.appliquer(locataire);
        JdbcClient.StatementSpec requete = valides.isEmpty() ? jdbc.sql(AdministrationsPopulationSql.POPULATION)
                : jdbc.sql(AdministrationsPopulationSql.POPULATION_DES_CODES).param("codes", valides);
        return lot(requete.param("locataire", locataire.valeur()).param("du", periode.du()).param("au", periode.au()), limite);
    }

    @Override
    @Transactional(readOnly = true)
    public LotAdministrationsVue duPatient(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                           int limite) {
        Optional<UUID> patient = uuid(patientId);
        if (patient.isEmpty()) {
            return VIDE;
        }
        portee.appliquer(locataire);
        return lot(jdbc.sql(AdministrationsPopulationSql.DU_PATIENT).param("locataire", locataire.valeur())
                .param("patient", patient.get()).param("du", periode.du()).param("au", periode.au()), limite);
    }

    private static LotAdministrationsVue lot(JdbcClient.StatementSpec requete, int limite) {
        List<AdministrationPopulationVue> lues = requete.param("limite", limite + 1)
                .query((ligne, rang) -> administration(ligne)).list();
        boolean depasse = lues.size() > limite;
        return new LotAdministrationsVue(depasse ? lues.subList(0, limite) : lues, depasse);
    }

    private static AdministrationPopulationVue administration(ResultSet ligne) throws SQLException {
        Optional<String> prescripteur = Optional.ofNullable(ligne.getString("prescripteur_source"));
        Optional<String> nom = Optional.ofNullable(ligne.getString("prescripteur_nom"));
        return new AdministrationPopulationVue(ligne.getObject("patient_id", UUID.class),
                Optional.ofNullable(ligne.getObject("sejour_id", UUID.class)), ligne.getString("antimicrobien_code"),
                quantite(ligne.getBigDecimal("quantite")), ligne.getString("unite"), ligne.getString("voie"),
                ligne.getObject("administree_le", LocalDateTime.class), ligne.getObject("jour", LocalDate.class),
                prescripteur.map(identifiant -> new PrescripteurVue(identifiant, nom)));
    }

    /** 1000.0000 se lit 1000 : jamais d'échelle négative. */
    private static BigDecimal quantite(BigDecimal lue) {
        BigDecimal reduite = lue.stripTrailingZeros();
        return reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }

    private static Optional<UUID> uuid(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
