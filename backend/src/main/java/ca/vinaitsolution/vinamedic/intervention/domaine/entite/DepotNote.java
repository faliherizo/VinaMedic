package ca.vinaitsolution.vinamedic.intervention.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotNonRecuperable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotNonRejouable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Dépôt d'une version signée au dossier de l'usager (VM-13c, ADR 0060, R-1 à R-6) : créé à la signature, avec la stratégie du tenant
 * à cet instant (un changement ultérieur ne le touche pas). La première version déposée d'une note est un original, les suivantes
 * des remplacements qui citent la version remplacée. {@code HL7_MDM} : déposé à l'accusé du moteur, sinon nouvel essai, au plus
 * {@value #TENTATIVES_MAXIMALES}, puis en échec rejouable ; {@code RECUPERATION} : déposé quand le système de l'établissement accuse.
 */
public final class DepotNote {

    public static final int TENTATIVES_MAXIMALES = 5;

    private final Identite identite;
    private Suivi suivi;

    /** Ce qui ne change jamais : dépôt, tenant, note, version signée, version remplacée, stratégie, création. */
    public record Identite(DepotId id, LocataireId locataire, NoteId note, Versions versions, StrategieDepotDossier strategie, Instant cree) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(note, "note");
            Objects.requireNonNull(versions, "versions");
            Objects.requireNonNull(cree, "cree");
            if (strategie == null || strategie == StrategieDepotDossier.AUCUN) {
                throw new IllegalArgumentException("Un dépôt a une stratégie de dépôt");
            }
        }
    }

    /** Version signée déposée et, pour un remplacement, la version déposée qu'elle remplace (antérieure). */
    public record Versions(int deposee, Optional<Integer> remplacee) {

        public Versions {
            Objects.requireNonNull(remplacee, "remplacee");
            if (deposee < 1 || remplacee.filter(version -> version < 1 || version >= deposee).isPresent()) {
                throw new IllegalArgumentException("Versions de dépôt incohérentes");
            }
        }
    }

    /** Statut, tentatives, dernier motif d'échec (code), identifiant de l'accusé du moteur, dernier traitement. */
    public record Suivi(StatutDepotDossier statut, int tentatives, Optional<String> motif, Optional<String> controle, Optional<Instant> traite) {

        public static final Suivi INITIAL = new Suivi(StatutDepotDossier.EN_ATTENTE, 0, Optional.empty(), Optional.empty(), Optional.empty());

        public Suivi {
            Objects.requireNonNull(statut, "statut");
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(controle, "controle");
            Objects.requireNonNull(traite, "traite");
        }
    }

    public DepotNote(Identite identite, Suivi suivi) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.suivi = Objects.requireNonNull(suivi, "suivi");
    }

    public static DepotNote creer(Identite identite) {
        return new DepotNote(identite, Suivi.INITIAL);
    }

    /** Accusé d'acceptation du moteur d'interface (MSA-1 = AA), avec l'identifiant du message accusé. */
    public void deposer(String controle, Instant le) {
        exigerEnvoiEnAttente();
        suivi = new Suivi(StatutDepotDossier.DEPOSE, suivi.tentatives() + 1, Optional.empty(), Optional.of(controle), Optional.of(le));
    }

    /** Envoi refusé ou impossible : nouvel essai au prochain passage, jusqu'à la dernière tentative permise. */
    public void echouer(String motif, Instant le) {
        exigerEnvoiEnAttente();
        int tentatives = suivi.tentatives() + 1;
        StatutDepotDossier statut = tentatives >= TENTATIVES_MAXIMALES ? StatutDepotDossier.ECHEC : StatutDepotDossier.EN_ATTENTE;
        suivi = new Suivi(statut, tentatives, Optional.of(motif), Optional.empty(), Optional.of(le));
    }

    /** Le système de l'établissement a récupéré le document. */
    public void accuser(Instant le) {
        if (identite.strategie() != StrategieDepotDossier.RECUPERATION || suivi.statut() != StatutDepotDossier.EN_ATTENTE) {
            throw new DepotNonRecuperable();
        }
        suivi = new Suivi(StatutDepotDossier.DEPOSE, suivi.tentatives(), Optional.empty(), Optional.empty(), Optional.of(le));
    }

    /** Un dépôt en échec repart en attente, ses tentatives remises à zéro. */
    public void rejouer() {
        if (suivi.statut() != StatutDepotDossier.ECHEC) {
            throw new DepotNonRejouable();
        }
        suivi = Suivi.INITIAL;
    }

    public boolean estRemplacement() {
        return identite.versions().remplacee().isPresent();
    }

    private void exigerEnvoiEnAttente() {
        if (identite.strategie() != StrategieDepotDossier.HL7_MDM || suivi.statut() != StatutDepotDossier.EN_ATTENTE) {
            throw new IllegalStateException("Seul un dépôt HL7 en attente s'envoie");
        }
    }

    public Identite identite() {
        return identite;
    }

    public Suivi suivi() {
        return suivi;
    }
}
