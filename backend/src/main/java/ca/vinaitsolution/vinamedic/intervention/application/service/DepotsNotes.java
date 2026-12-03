package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;

import java.util.Optional;

/**
 * Signature et dépôt forment un tout (VM-13c, ADR 0060, R-1, R-2, R-6) : la note signée est enregistrée et, si la stratégie du tenant
 * n'est pas {@code AUCUN}, son dépôt est créé dans la même unité de travail, avec cette stratégie ; la version déposée remplace la
 * dernière version déposée de la note, s'il y en a une.
 */
public class DepotsNotes {

    /** Identifiants et unité de travail. */
    public record Services(GenerateurIdentifiant generateur, UniteDeTravail unite) {
    }

    private final EcrituresNotes ecritures;
    private final ParametresNotesRepository parametres;
    private final DepotNoteRepository depots;
    private final Services services;

    public DepotsNotes(EcrituresNotes ecritures, ParametresNotesRepository parametres, DepotNoteRepository depots, Services services) {
        this.ecritures = ecritures;
        this.parametres = parametres;
        this.depots = depots;
        this.services = services;
    }

    public void enregistrerSignee(NoteEvolutive note) {
        services.unite().executer(() -> {
            ecritures.enregistrer(note);
            note.signatureCourante().ifPresent(signee -> deposer(note, signee));
            return note;
        });
    }

    private void deposer(NoteEvolutive note, SignatureNote signee) {
        LocataireId locataire = note.identite().locataire();
        StrategieDepotDossier strategie = parametres.lire(locataire).depot().strategie();
        if (strategie == StrategieDepotDossier.AUCUN) {
            return;
        }
        Optional<Integer> remplacee = depots.dernier(locataire, note.identite().id())
                .map(dernier -> dernier.identite().versions().deposee());
        depots.ajouter(DepotNote.creer(new DepotNote.Identite(new DepotId(services.generateur().nouveau()), locataire,
                note.identite().id(), new DepotNote.Versions(signee.version(), remplacee), strategie, signee.le())));
    }
}
