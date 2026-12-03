package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.sql.NotesSql;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Optional;
import java.util.UUID;

/** Paramètres des notes du tenant (une ligne par tenant, créée à la première désignation). */
@Repository
public class ParametresNotesRepositoryAdaptateur implements ParametresNotesRepository {

    private final InterventionRepositoryAdaptateur.Outils outils;

    public ParametresNotesRepositoryAdaptateur(InterventionRepositoryAdaptateur.Outils outils) {
        this.outils = outils;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresNotes lire(LocataireId locataire) {
        outils.portee().appliquer(locataire);
        return outils.jdbc().sql(NotesSql.PARAMETRES).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new ParametresNotes(Optional.ofNullable(ligne.getObject(1, UUID.class)), depot(ligne),
                        StrategieSignature.valueOf(ligne.getString("strategie_signature"))))
                .optional().orElse(ParametresNotes.AUCUN);
    }

    @Override
    @Transactional
    public void enregistrer(LocataireId locataire, ParametresNotes parametres) {
        outils.portee().appliquer(locataire);
        Optional<DestinationMllp> destination = parametres.depot().destination();
        outils.jdbc().sql(NotesSql.ENREGISTRER_PARAMETRES).param("locataire", locataire.valeur())
                .param("type", parametres.typeAssuranceMaladie().orElse(null), Types.OTHER)
                .param("strategie", parametres.depot().strategie().name())
                .param("hote", destination.map(DestinationMllp::hote).orElse(null), Types.VARCHAR)
                .param("port", destination.map(DestinationMllp::port).orElse(null), Types.INTEGER)
                .param("tls", destination.map(DestinationMllp::estTls).orElse(false))
                .param("signature", parametres.signature().name()).update();
    }

    /** Stratégie de dépôt et destination (VM-13c) ; une destination n'est lue que pour la stratégie qui l'exige (contrainte en base). */
    private static ParametresNotes.Depot depot(ResultSet ligne) throws SQLException {
        StrategieDepotDossier strategie = StrategieDepotDossier.valueOf(ligne.getString("strategie_depot"));
        String hote = ligne.getString("destination_hote");
        int port = ligne.getInt("destination_port");
        boolean estTls = ligne.getBoolean("destination_tls");
        return new ParametresNotes.Depot(strategie, Optional.ofNullable(hote).map(present -> new DestinationMllp(present, port, estTls)));
    }
}
