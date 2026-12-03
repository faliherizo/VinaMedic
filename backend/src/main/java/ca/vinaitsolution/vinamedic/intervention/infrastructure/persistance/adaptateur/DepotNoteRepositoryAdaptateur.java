package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresDepots;
import ca.vinaitsolution.vinamedic.intervention.application.port.DepotNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.DepotNoteDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.DepotNoteJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur.DepotsPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Boîte d'envoi des dépôts (VM-13c, ADR 0009 : Spring Data JPA) : un dépôt chargé l'est sous verrou de ligne (rejeu, accusé), les
 * envois en attente sautent les lignes déjà verrouillées par un autre passage ; la mise à jour ne touche que le suivi.
 */
@Repository
public class DepotNoteRepositoryAdaptateur implements DepotNoteRepository, DepotNoteLecture {

    private final DepotNoteDepot depot;
    private final PorteeLocataire portee;

    public DepotNoteRepositoryAdaptateur(DepotNoteDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(DepotNote nouveau) {
        portee.appliquer(nouveau.identite().locataire());
        depot.save(DepotsPersistanceMappeur.jpa(nouveau));
    }

    @Override
    @Transactional
    public void mettreAJour(DepotNote modifie) {
        LocataireId locataire = modifie.identite().locataire();
        portee.appliquer(locataire);
        DepotNoteJpa ligne = depot.findByLocataireIdAndId(locataire.valeur(), modifie.identite().id().valeur())
                .orElseThrow(DepotIntrouvable::new);
        ligne.suivre(DepotsPersistanceMappeur.suivi(modifie.suivi()));
        depot.save(ligne);
    }

    @Override
    @Transactional
    public DepotNote charger(LocataireId locataire, DepotId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(DepotsPersistanceMappeur::depot)
                .orElseThrow(DepotIntrouvable::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DepotNote> dernier(LocataireId locataire, NoteId note) {
        portee.appliquer(locataire);
        return depot.findFirstByLocataireIdAndNoteIdOrderByVersionDeposeeDesc(locataire.valeur(), note.valeur())
                .map(DepotsPersistanceMappeur::depot);
    }

    @Override
    @Transactional
    public List<DepotNote> aEnvoyer(LocataireId locataire, int limite) {
        portee.appliquer(locataire);
        return depot.aEnvoyer(locataire.valeur(), limite).stream().map(DepotsPersistanceMappeur::depot).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DepotVue> lister(LocataireId locataire, CriteresDepots criteres, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<DepotNoteJpa> page = depot.lister(locataire.valeur(),
                criteres.statut().map(Enum::name).orElse(null), criteres.strategie().map(Enum::name).orElse(null),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent().stream().map(DepotsPersistanceMappeur::vue).toList(), pagination.page(), pagination.taille(),
                page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepotVue> parNote(LocataireId locataire, NoteId note) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndNoteIdOrderByVersionDeposeeAsc(locataire.valeur(), note.valeur()).stream()
                .map(DepotsPersistanceMappeur::vue).toList();
    }
}
