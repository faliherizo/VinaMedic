package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.application.port.VerificationIdentite;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SignerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.ScellementNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.DepotsNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ReauthentificationIndisponible;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.SignatureRefusee;

import java.time.Instant;

/**
 * Signe la version courante (EF-15, ADR 0054) : la note est chargée (404) puis l'identité est prouvée par le mot de passe ressaisi
 * (403 refusé, 403 indisponible) ; la forme canonique (note, version, signataire, instant, contenu) est scellée, puis la signature
 * s'ajoute sur la version lue (409 si dépassée ou déjà signée) ; le dépôt au dossier est créé avec elle (VM-13c).
 */
public class SignerNoteGestionnaire {

    private final EcrituresNotes ecritures;
    private final VerificationIdentite identite;
    private final ScellementNotes scellement;
    private final DepotsNotes depots;

    public SignerNoteGestionnaire(EcrituresNotes ecritures, VerificationIdentite identite, ScellementNotes scellement, DepotsNotes depots) {
        this.ecritures = ecritures;
        this.identite = identite;
        this.scellement = scellement;
        this.depots = depots;
    }

    public VersionAgregat traiter(SignerNoteCommande commande) {
        NoteEvolutive note = ecritures.charger(commande.locataire(), commande.id());
        SignerNoteCommande.Preuve preuve = commande.preuve();
        VerificationIdentite.Resultat resultat = identite.verifier(commande.locataire(), new VerificationIdentite.Preuve(
                commande.signataire().sujet(), preuve.methode(), preuve.motDePasse(), preuve.origine()));
        if (resultat == VerificationIdentite.Resultat.INDISPONIBLE) {
            throw new ReauthentificationIndisponible();
        }
        if (resultat == VerificationIdentite.Resultat.REFUSEE) {
            throw new SignatureRefusee();
        }
        Instant maintenant = ecritures.maintenant();
        String formeCanonique = note.aSigner(commande.signataire(), maintenant);
        note.signer(scellement.sceller(commande.locataire(), formeCanonique), commande.signataire(),
                new Modification(commande.versionLue(), commande.signataire(), maintenant));
        depots.enregistrerSignee(note);
        return note.revision().version();
    }
}
