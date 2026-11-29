package ca.vinaitsolution.vinamedic.intervention.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.InterventionJournalisee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.HistoriqueComplet;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.AlerteRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Correction;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NatureEntree;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Saisie;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Suivi;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Intervention d'antibiogouvernance (EF-13) : typée, rattachée à un usager et, le cas échéant, à l'alerte à laquelle elle
 * répond ; son historique est en ajout seul (ADR 0051). Consignation, suivis datés et corrections motivées sont des entrées
 * ajoutées ; l'état courant (type, résultat, recommandation) n'en est que la projection : la dernière entrée qui pose une valeur
 * l'emporte. Chaque écriture fait succéder la révision sur la version lue (ADR 0040).
 */
public final class Intervention {

    public static final int ENTREES_MAXIMALES = 100;
    public static final String CORRECTION_SANS_EFFET = "intervention.correction.sans-effet";

    /** Ce qui ne change jamais : l'intervention, son tenant, son usager, son alerte. */
    public record Identite(InterventionId id, LocataireId locataire, PatientRef patient, Optional<AlerteRef> alerte) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(patient, "patient");
            Objects.requireNonNull(alerte, "alerte");
        }
    }

    private final Identite identite;
    private final List<EntreeHistorique> historique;
    private final int entreesEnregistrees;
    private final VersionAgregat versionChargee;
    private Revision revision;

    /** Reconstitution : l'historique enregistré (rangs 1 à n, la consignation en tête) et la révision courante. */
    public Intervention(Identite identite, List<EntreeHistorique> historique, Revision revision) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.revision = Objects.requireNonNull(revision, "revision");
        if (historique.isEmpty() || historique.getFirst().nature() != NatureEntree.CONSIGNATION) {
            throw new IllegalArgumentException("Historique sans consignation");
        }
        this.historique = new ArrayList<>(historique);
        this.entreesEnregistrees = historique.size();
        this.versionChargee = revision.version();
    }

    private Intervention(Identite identite, EntreeHistorique consignation, Revision revision) {
        this.identite = identite;
        this.historique = new ArrayList<>(List.of(consignation));
        this.entreesEnregistrees = 0;
        this.revision = revision;
        this.versionChargee = revision.version();
    }

    /** Consigne l'intervention ce jour : entrée 1 (type, recommandation, résultat éventuel), révision initiale de son auteur. */
    public static Intervention consigner(Identite identite, Saisie saisie, EntreeHistorique.Ecriture ecriture, LocalDate aujourdhui) {
        EntreeHistorique consignation = new EntreeHistorique(1, NatureEntree.CONSIGNATION, aujourdhui, ecriture,
                new EntreeHistorique.Valeurs(Optional.of(saisie.type()), saisie.resultat(), Optional.of(saisie.recommandation())),
                Optional.empty());
        return new Intervention(Objects.requireNonNull(identite, "identite"), consignation,
                Revision.initiale(ecriture.par(), ecriture.le()));
    }

    /** Suivi daté : au plus tôt le jour de l'intervention, au plus tard aujourd'hui ; le résultat obtenu devient le courant. */
    public void suivre(Suivi suivi, LocalDate aujourdhui, Modification modification) {
        if (suivi.date().isBefore(du()) || suivi.date().isAfter(aujourdhui)) {
            throw ValidationEchouee.surLeChamp("date", Suivi.DATE_INVALIDE);
        }
        ajouter(new Ajout(NatureEntree.SUIVI, suivi.date(), new EntreeHistorique.Valeurs(Optional.empty(), suivi.resultat(),
                Optional.of(suivi.commentaire())), Optional.empty()), modification);
    }

    /** Correction motivée : au moins une valeur différente de l'état courant ; l'entrée corrigée reste dans l'historique. */
    public void corriger(Correction correction, LocalDate aujourdhui, Modification modification) {
        Optional<CodeValeur> type = correction.type().filter(code -> !code.equals(type()));
        Optional<CodeValeur> resultat = correction.resultat().filter(code -> !Optional.of(code).equals(resultat()));
        Optional<Texte> recommandation = correction.recommandation().filter(texte -> !texte.equals(recommandation()));
        if (type.isEmpty() && resultat.isEmpty() && recommandation.isEmpty()) {
            throw ValidationEchouee.surLeChamp("correction", CORRECTION_SANS_EFFET);
        }
        ajouter(new Ajout(NatureEntree.CORRECTION, aujourdhui, new EntreeHistorique.Valeurs(type, resultat, recommandation),
                Optional.of(correction.motif())), modification);
    }

    /** Entrée à ajouter, avant son rang et son écriture. */
    private record Ajout(NatureEntree nature, LocalDate datee, EntreeHistorique.Valeurs valeurs, Optional<Texte> motif) {
    }

    private void ajouter(Ajout ajout, Modification modification) {
        if (historique.size() >= ENTREES_MAXIMALES) {
            throw new HistoriqueComplet();
        }
        revision = revision.succeder(modification);
        historique.add(new EntreeHistorique(historique.size() + 1, ajout.nature(), ajout.datee(),
                new EntreeHistorique.Ecriture(modification.le(), modification.auteur()), ajout.valeurs(), ajout.motif()));
    }

    /** Événements de la piste d'audit (EF-34) pour les entrées ajoutées depuis la reconstitution, en types neutres. */
    public List<InterventionJournalisee> evenements() {
        return entreesNouvelles().stream().map(entree -> new InterventionJournalisee(locataire(), entree.ecriture().par(),
                id().valeur(), identite.patient().valeur(), entree.nature().name())).toList();
    }

    public CodeValeur type() {
        return derniere(valeurs -> valeurs.type()).orElseThrow();
    }

    /** Résultat courant ; vide : en attente de réponse. */
    public Optional<CodeValeur> resultat() {
        return derniere(EntreeHistorique.Valeurs::resultat);
    }

    public Texte recommandation() {
        return historique.reversed().stream().filter(entree -> entree.nature() != NatureEntree.SUIVI)
                .map(entree -> entree.valeurs().texte()).flatMap(Optional::stream).findFirst().orElseThrow();
    }

    /** Jour de l'intervention (consignation). */
    public LocalDate du() {
        return historique.getFirst().datee();
    }

    public Optional<LocalDate> dernierSuiviDu() {
        return historique.reversed().stream().filter(entree -> entree.nature() == NatureEntree.SUIVI)
                .map(EntreeHistorique::datee).findFirst();
    }

    private <T> Optional<T> derniere(Function<EntreeHistorique.Valeurs, Optional<T>> valeur) {
        return historique.reversed().stream().map(entree -> valeur.apply(entree.valeurs())).flatMap(Optional::stream).findFirst();
    }

    public Identite identite() {
        return identite;
    }

    public InterventionId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public EntreeHistorique consignation() {
        return historique.getFirst();
    }

    public List<EntreeHistorique> historique() {
        return List.copyOf(historique);
    }

    /** Entrées ajoutées depuis la reconstitution (toutes pour une intervention nouvelle) : à insérer, rangs à la suite. */
    public List<EntreeHistorique> entreesNouvelles() {
        return List.copyOf(historique.subList(entreesEnregistrees, historique.size()));
    }

    public Revision revision() {
        return revision;
    }

    /** Version à la reconstitution : l'écriture de l'état courant y est conditionnelle (ADR 0040). */
    public VersionAgregat versionChargee() {
        return versionChargee;
    }
}
