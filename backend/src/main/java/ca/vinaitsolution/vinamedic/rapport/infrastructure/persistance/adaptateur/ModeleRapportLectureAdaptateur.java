package ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.rapport.application.port.ModeleRapportLecture;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.depot.ModeleRapportDepot;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.mappeur.ModeleRapportPersistanceMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Modèles de rapport lus en vues (CQRS, ADR 0003), par code. */
@Repository
public class ModeleRapportLectureAdaptateur implements ModeleRapportLecture {

    private final ModeleRapportDepot depot;
    private final ModeleRapportPersistanceMappeur mappeur;
    private final PorteeLocataire portee;

    public ModeleRapportLectureAdaptateur(ModeleRapportDepot depot, ModeleRapportPersistanceMappeur mappeur, PorteeLocataire portee) {
        this.depot = depot;
        this.mappeur = mappeur;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModeleRapportVue> lister(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdOrderByCodeAsc(locataire.valeur(), Limit.of(ReferentielBorne.MAXIMUM)).stream().map(mappeur::vue).toList();
    }
}
