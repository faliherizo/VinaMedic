package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.sql.NotesSql;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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
                .query((ligne, rang) -> new ParametresNotes(Optional.ofNullable(ligne.getObject(1, UUID.class)))).optional()
                .orElse(ParametresNotes.AUCUN);
    }

    @Override
    @Transactional
    public void enregistrer(LocataireId locataire, ParametresNotes parametres) {
        outils.portee().appliquer(locataire);
        outils.jdbc().sql(NotesSql.ENREGISTRER_PARAMETRES).param("locataire", locataire.valeur())
                .param("type", parametres.typeAssuranceMaladie().orElse(null), Types.OTHER).update();
    }
}
