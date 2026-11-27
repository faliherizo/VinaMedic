package ca.vinaitsolution.vinamedic.identite.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EmpreinteMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EtatCompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Compte local d'un utilisateur (EF-30, EF-32, ADR 0039). Invariants : sans mot de passe défini, ou verrouillé, il n'authentifie
 * personne ; le N-ième échec consécutif le verrouille pour la durée du tenant ; définir un mot de passe lève le verrouillage et
 * incrémente la génération, ce qui révoque toutes les sessions ouvertes avec l'ancien.
 */
public final class CompteLocal {

    private final LocataireId locataire;
    private final UtilisateurId utilisateur;
    private CourrielCompte courriel;
    private EtatCompteLocal etat;

    public CompteLocal(LocataireId locataire, UtilisateurId utilisateur, CourrielCompte courriel, EtatCompteLocal etat) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.utilisateur = Objects.requireNonNull(utilisateur, "utilisateur");
        this.courriel = Objects.requireNonNull(courriel, "courriel");
        this.etat = Objects.requireNonNull(etat, "etat");
    }

    /** Compte ouvert par l'administrateur des accès : la personne définira son mot de passe par le lien reçu. */
    public static CompteLocal ouvrir(Utilisateur utilisateur, CourrielCompte courriel) {
        return new CompteLocal(utilisateur.locataire(), utilisateur.id(), courriel, EtatCompteLocal.initial());
    }

    public void changerCourriel(CourrielCompte nouveau) {
        courriel = Objects.requireNonNull(nouveau, "nouveau");
    }

    public boolean estVerrouille(Instant maintenant) {
        return etat.verrouilleJusqua().filter(maintenant::isBefore).isPresent();
    }

    /** Un mot de passe est défini et le compte n'est pas verrouillé. */
    public boolean peutSAuthentifier(Instant maintenant) {
        return etat.empreinte().isPresent() && !estVerrouille(maintenant);
    }

    /** Échec de vérification ; le N-ième consécutif verrouille le compte et remet le compteur à zéro. */
    public void enregistrerEchec(Instant maintenant, ParametresConnexionLocale parametres) {
        int echecs = etat.echecs() + 1;
        etat = echecs >= parametres.essaisMaximum()
                ? new EtatCompteLocal(etat.empreinte(), etat.generation(), 0, Optional.of(maintenant.plus(parametres.verrouillage())))
                : new EtatCompteLocal(etat.empreinte(), etat.generation(), echecs, etat.verrouilleJusqua());
    }

    public void enregistrerSucces() {
        etat = new EtatCompteLocal(etat.empreinte(), etat.generation(), 0, Optional.empty());
    }

    public void definirMotDePasse(EmpreinteMotDePasse empreinte) {
        etat = new EtatCompteLocal(Optional.of(empreinte), etat.generation() + 1, 0, Optional.empty());
    }

    public LocataireId locataire() {
        return locataire;
    }

    public UtilisateurId utilisateur() {
        return utilisateur;
    }

    public CourrielCompte courriel() {
        return courriel;
    }

    public EtatCompteLocal etat() {
        return etat;
    }
}
