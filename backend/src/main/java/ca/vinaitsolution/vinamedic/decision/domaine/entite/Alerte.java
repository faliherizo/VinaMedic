package ca.vinaitsolution.vinamedic.decision.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.AlerteEmise;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.EtatAlerteIncompatible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TransitionAlerte;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Alerte d'un usager pour une règle (EF-11). Ouverte (nouvelle, vue, reportée), elle est actualisée par chaque nouveau constat
 * sans être dupliquée ; un report échu la rend de nouveau « nouvelle » (réarmement) ; close (traitée, impertinente), elle ne
 * change plus. Chaque changement d'état ajoute une transition à l'historique (ajout seul) et, s'il vient d'une personne, fait
 * succéder la révision (ADR 0040) ; un changement fait par le dépistage avance la version sans auteur.
 */
public final class Alerte {

    public static final int REPORT_MAXIMAL_JOURS = 365;
    public static final int MOTIF_MAXIMAL = 500;
    public static final String REPORT_INVALIDE = "decision.alerte.report-invalide";
    public static final String MOTIF_INVALIDE = "decision.alerte.motif-invalide";

    /** Ce qui ne change jamais : l'alerte et sa clé usager × règle. */
    public record Identite(AlerteId id, CleAlerte cle) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(cle, "cle");
        }
    }

    /** État enregistré : état, report, jour d'entrée dans « nouvelle », jour de clôture, instants d'émission et du dernier constat. */
    public record Suivi(EtatAlerte etat, Optional<LocalDate> reporteeAu, LocalDate nouvelleDu, Optional<LocalDate> closeDu,
                        Instant emiseLe, Instant constateLe) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(reporteeAu, "reporteeAu");
            Objects.requireNonNull(nouvelleDu, "nouvelleDu");
            Objects.requireNonNull(closeDu, "closeDu");
            Objects.requireNonNull(emiseLe, "emiseLe");
            Objects.requireNonNull(constateLe, "constateLe");
        }
    }

    /** Ce que la base connaît d'une alerte enregistrée : sa révision et le nombre de lignes de son historique. */
    public record Enregistrement(Revision revision, int transitions) {

        public Enregistrement {
            Objects.requireNonNull(revision, "revision");
        }
    }

    private final Identite identite;
    private Emission emission;
    private Suivi suivi;
    private Revision revision;
    private final VersionAgregat versionChargee;
    private final int transitionsEnregistrees;
    private final List<TransitionAlerte> transitionsNouvelles = new ArrayList<>();
    private boolean estConstatee;

    /** Reconstitution d'une alerte enregistrée, à sa révision, dont l'historique compte déjà quelques lignes. */
    public Alerte(Identite identite, Emission emission, Suivi suivi, Enregistrement enregistrement) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.emission = Objects.requireNonNull(emission, "emission");
        this.suivi = Objects.requireNonNull(suivi, "suivi");
        this.revision = enregistrement.revision();
        this.versionChargee = revision.version();
        this.transitionsEnregistrees = enregistrement.transitions();
    }

    /** Alerte émise par le dépistage : « nouvelle » du jour, version initiale sans auteur. */
    public static Alerte emettre(Identite identite, Emission emission, LocalDate jour, Instant maintenant) {
        Alerte alerte = new Alerte(identite, emission, new Suivi(EtatAlerte.NOUVELLE, Optional.empty(), jour, Optional.empty(),
                maintenant, maintenant), new Enregistrement(new Revision(VersionAgregat.INITIALE, Optional.empty(), maintenant), 0));
        alerte.transitionsNouvelles.add(TransitionAlerte.parLeDepistage(EtatAlerte.NOUVELLE, maintenant));
        return alerte;
    }

    /**
     * Nouveau constat sur l'alerte ouverte : motif, version de la règle et priorité actualisés, sans doublon, et sans avancer la
     * révision (le constat ne fait pas échouer l'action d'une personne sur la version qu'elle a lue). Un report échu ramène
     * l'alerte à « nouvelle » : la règle se vérifie encore, puisqu'elle vient d'être constatée ; rend {@code true} dans ce cas
     * (réarmement, qui avance la révision).
     */
    public boolean constater(Emission constat, LocalDate jour, Instant maintenant) {
        exigerOuverte();
        emission = constat;
        estConstatee = true;
        suivi = new Suivi(suivi.etat(), suivi.reporteeAu(), suivi.nouvelleDu(), suivi.closeDu(), suivi.emiseLe(), maintenant);
        return rearmerSiEchue(jour, maintenant);
    }

    /** Report échu (date atteinte) : l'alerte redevient « nouvelle » ce jour-là ; rend {@code true} si elle l'est devenue. */
    private boolean rearmerSiEchue(LocalDate jour, Instant maintenant) {
        boolean echue = suivi.etat() == EtatAlerte.REPORTEE && suivi.reporteeAu().filter(date -> !date.isAfter(jour)).isPresent();
        if (echue) {
            suivi = new Suivi(EtatAlerte.NOUVELLE, Optional.empty(), jour, Optional.empty(), suivi.emiseLe(), suivi.constateLe());
            revision = new Revision(revision.version().suivante(), Optional.empty(), maintenant);
            transitionsNouvelles.add(TransitionAlerte.parLeDepistage(EtatAlerte.NOUVELLE, maintenant));
        }
        return echue;
    }

    public void marquerVue(Modification modification) {
        if (suivi.etat() != EtatAlerte.NOUVELLE) {
            throw new EtatAlerteIncompatible();
        }
        changer(transition(EtatAlerte.VUE, modification, Optional.empty(), Optional.empty()), Optional.empty(), modification);
    }

    /** Reporte l'alerte ouverte au plus tôt à demain, au plus dans {@value #REPORT_MAXIMAL_JOURS} jours. */
    public void reporter(LocalDate jusquAu, LocalDate aujourdhui, Modification modification) {
        if (jusquAu == null || !jusquAu.isAfter(aujourdhui) || jusquAu.isAfter(aujourdhui.plusDays(REPORT_MAXIMAL_JOURS))) {
            throw ValidationEchouee.surLeChamp("jusquAu", REPORT_INVALIDE);
        }
        exigerOuverte();
        changer(transition(EtatAlerte.REPORTEE, modification, Optional.of(jusquAu), Optional.empty()), Optional.empty(),
                modification);
    }

    /** Close l'alerte ouverte comme impertinente, avec son motif (1 à {@value #MOTIF_MAXIMAL} caractères). */
    public void declarerImpertinente(String motif, LocalDate aujourdhui, Modification modification) {
        if (motif == null || motif.isBlank() || motif.length() > MOTIF_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_INVALIDE);
        }
        exigerOuverte();
        changer(transition(EtatAlerte.IMPERTINENTE, modification, Optional.empty(), Optional.of(motif.strip())),
                Optional.of(aujourdhui), modification);
    }

    /** Close l'alerte ouverte comme traitée (intervention consignée, VM-12). */
    public void traiter(LocalDate aujourdhui, Modification modification) {
        exigerOuverte();
        changer(transition(EtatAlerte.TRAITEE, modification, Optional.empty(), Optional.empty()), Optional.of(aujourdhui),
                modification);
    }

    /** « Nouvelle du jour » (EF-11) : nouvelle, et devenue telle ce jour-là (émise ou réarmée). */
    public boolean estNouvelleDuJour(LocalDate jour) {
        return suivi.etat() == EtatAlerte.NOUVELLE && suivi.nouvelleDu().equals(jour);
    }

    /** Événement publié à l'émission ({@code CREEE}) ou au réarmement ({@code REARMEE}), en types neutres. */
    public AlerteEmise evenement(String raison, Instant le) {
        return new AlerteEmise(locataire(), id().valeur(), identite.cle().patient().valeur(), identite.cle().regle().valeur(),
                emission.strategie().name(), emission.nature().name(), emission.priorite().code(), emission.priorite().rang(),
                raison, le);
    }

    private static TransitionAlerte transition(EtatAlerte etat, Modification modification, Optional<LocalDate> reporteeAu,
                                               Optional<String> motif) {
        return new TransitionAlerte(etat, modification.le(), Optional.of(modification.auteur()), reporteeAu, motif);
    }

    private void changer(TransitionAlerte transition, Optional<LocalDate> closeDu, Modification modification) {
        revision = revision.succeder(modification);
        suivi = new Suivi(transition.etat(), transition.reporteeAu(), suivi.nouvelleDu(), closeDu, suivi.emiseLe(),
                suivi.constateLe());
        transitionsNouvelles.add(transition);
    }

    private void exigerOuverte() {
        if (!suivi.etat().estOuverte()) {
            throw new EtatAlerteIncompatible();
        }
    }

    public Identite identite() {
        return identite;
    }

    public AlerteId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.cle().locataire();
    }

    public Emission emission() {
        return emission;
    }

    public Suivi suivi() {
        return suivi;
    }

    public Revision revision() {
        return revision;
    }

    /** Un constat a actualisé l'émission (motif, règle, priorité, suggestion) depuis la reconstitution. */
    public boolean estConstatee() {
        return estConstatee;
    }

    /** L'état a changé depuis la reconstitution (action d'une personne ou réarmement) : la révision a avancé. */
    public boolean estModifiee() {
        return !revision.version().equals(versionChargee);
    }

    /** Version de l'alerte à sa reconstitution : l'écriture est conditionnelle à celle-ci (ADR 0040). */
    public VersionAgregat versionChargee() {
        return versionChargee;
    }

    /** Lignes d'historique déjà enregistrées : la première transition nouvelle prend le rang suivant. */
    public int transitionsEnregistrees() {
        return transitionsEnregistrees;
    }

    /** Transitions survenues depuis la reconstitution, à ajouter à l'historique. */
    public List<TransitionAlerte> transitionsNouvelles() {
        return List.copyOf(transitionsNouvelles);
    }
}
