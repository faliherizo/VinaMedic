package ca.vinaitsolution.vinamedic.patient.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.application.port.IdentifiantsEnClair;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentifiantEnClairVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql.PatientLectureSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Identifiants déchiffrés par lots (ADR 0016) ; se joint à la transaction de l'export, sous la RLS du tenant. */
@Component
public class IdentifiantsEnClairAdaptateur implements IdentifiantsEnClair {

    private static final String AVANT_TOUT = new UUID(0L, 0L).toString();

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final ChiffrementIdentifiants chiffrement;

    public IdentifiantsEnClairAdaptateur(JdbcClient jdbc, PorteeLocataire portee, ChiffrementIdentifiants chiffrement) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.chiffrement = chiffrement;
    }

    @Override
    @Transactional(readOnly = true)
    public List<IdentifiantEnClairVue> suivants(LocataireId locataire, Optional<String> apres, int limite) {
        if (limite < 1 || limite > LOT_MAXIMAL) {
            throw new IllegalArgumentException("lot hors 1-" + LOT_MAXIMAL);
        }
        portee.appliquer(locataire);
        return jdbc.sql(PatientLectureSql.IDENTIFIANTS_SUIVANTS).param("locataire", locataire.valeur())
                .param("apres", apres.orElse(AVANT_TOUT)).param("limite", limite)
                .query((ligne, rang) -> enClair(locataire, ligne)).list();
    }

    private IdentifiantEnClairVue enClair(LocataireId locataire, ResultSet ligne) throws SQLException {
        UUID type = ligne.getObject("type_identifiant_id", UUID.class);
        String valeur = chiffrement.dechiffrer(locataire, new TypeIdentifiantRef(type),
                new ValeurChiffree(Base64.getEncoder().encodeToString(ligne.getBytes("valeur_chiffree"))));
        return new IdentifiantEnClairVue(ligne.getString("id"), ligne.getString("patient_id"), type.toString(),
                Optional.ofNullable(ligne.getString("installation_id")), valeur, ligne.getObject("cree_le", OffsetDateTime.class).toInstant());
    }
}
