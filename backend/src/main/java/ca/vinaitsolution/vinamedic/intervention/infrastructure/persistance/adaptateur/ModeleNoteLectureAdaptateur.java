package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.intervention.application.port.ModeleNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ModeleNoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.ModeleNoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.ModeleNoteJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur.NotesPersistanceMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Modèles de note lus en vues (CQRS, ADR 0003). */
@Repository
public class ModeleNoteLectureAdaptateur implements ModeleNoteLecture {

    private final ModeleNoteDepot depot;
    private final NotesPersistanceMappeur mappeur;
    private final PorteeLocataire portee;

    public ModeleNoteLectureAdaptateur(ModeleNoteDepot depot, NotesPersistanceMappeur mappeur, PorteeLocataire portee) {
        this.depot = depot;
        this.mappeur = mappeur;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModeleNoteVue> lister(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdOrderByCodeAsc(locataire.valeur(), Limit.of(ReferentielBorne.MAXIMUM)).stream().map(this::vue)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ModeleNoteVue> parId(LocataireId locataire, ModeleNoteId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(this::vue);
    }

    private ModeleNoteVue vue(ModeleNoteJpa jpa) {
        ModeleNoteJpa.Ligne ligne = jpa.ligne();
        ModeleNoteJpa.Definition definition = ligne.definition();
        return new ModeleNoteVue(ligne.id(), ligne.code(), mappeur.libelles(definition.libelles()), definition.typeDocument(),
                definition.corps(), definition.estActif(), ligne.revision().version());
    }
}
