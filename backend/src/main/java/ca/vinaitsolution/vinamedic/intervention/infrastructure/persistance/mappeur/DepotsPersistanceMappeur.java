package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.DepotNoteJpa;

import java.util.Optional;

/** Dépôts (VM-13c) : domaine ↔ ligne JPA ↔ vue. */
public final class DepotsPersistanceMappeur {

    private DepotsPersistanceMappeur() {
    }

    public static DepotNoteJpa jpa(DepotNote depot) {
        DepotNote.Identite identite = depot.identite();
        return new DepotNoteJpa(new DepotNoteJpa.Identite(identite.locataire().valeur(), identite.id().valeur(), identite.note().valeur(),
                identite.versions().deposee(), identite.versions().remplacee().orElse(null), identite.strategie().name(), identite.cree()),
                suivi(depot.suivi()));
    }

    public static DepotNoteJpa.Suivi suivi(DepotNote.Suivi suivi) {
        return new DepotNoteJpa.Suivi(suivi.statut().name(), suivi.tentatives(), suivi.motif().orElse(null),
                suivi.controle().orElse(null), suivi.traite().orElse(null));
    }

    public static DepotNote depot(DepotNoteJpa jpa) {
        DepotNoteJpa.Identite identite = jpa.identite();
        DepotNoteJpa.Suivi suivi = jpa.suivi();
        return new DepotNote(new DepotNote.Identite(new DepotId(identite.id()), new LocataireId(identite.locataireId()),
                new NoteId(identite.noteId()), new DepotNote.Versions(identite.versionDeposee(),
                Optional.ofNullable(identite.versionRemplacee())), StrategieDepotDossier.valueOf(identite.strategie()), identite.creeLe()),
                new DepotNote.Suivi(StatutDepotDossier.valueOf(suivi.statut()), suivi.tentatives(), Optional.ofNullable(suivi.motif()),
                        Optional.ofNullable(suivi.controle()), Optional.ofNullable(suivi.traiteLe())));
    }

    public static DepotVue vue(DepotNoteJpa jpa) {
        DepotNoteJpa.Identite identite = jpa.identite();
        DepotNoteJpa.Suivi suivi = jpa.suivi();
        return new DepotVue(identite.id(), identite.noteId(), identite.versionDeposee(), Optional.ofNullable(identite.versionRemplacee()),
                identite.strategie(), new DepotVue.Etat(suivi.statut(), suivi.tentatives(), Optional.ofNullable(suivi.motif()),
                identite.creeLe(), Optional.ofNullable(suivi.traiteLe())));
    }
}
