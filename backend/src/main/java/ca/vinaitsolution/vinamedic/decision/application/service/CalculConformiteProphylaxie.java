package ca.vinaitsolution.vinamedic.decision.application.service;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.vue.ConformiteProphylaxieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.LotCasChirurgicauxVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.BilanConformite;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CibleChirurgicale;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Calcul de la conformité des chirurgies d'une période (EF-28, ADR 0051), hors du gestionnaire de requête (ADR 0050) : chaque
 * chirurgie est jugée par chaque règle d'antibioprophylaxie dont une version est en vigueur le jour de son incision, sur le
 * contexte clinique de l'usager (le même que celui du dépistage), lu une fois par usager et jour.
 */
public final class CalculConformiteProphylaxie {

    /** Ce que la conformité lit : chirurgies, règles, contexte clinique, stratégies d'antibioprophylaxie. */
    public record Sources(ActesChirurgicaux actes, RegleRepository regles, ContexteClinique contexte,
                          PolitiquesProphylaxie politiques) {
    }

    /** Comptes d'une règle en cours de calcul et stratégie de la dernière version qui a jugé. */
    private record Cumul(RegleDepistage regle, TypeCritere strategie, BilanConformite bilan) {
    }

    private final Sources sources;
    private final LocataireId locataire;
    private final LocalDate aujourdhui;
    private final List<RegleDepistage> regles;
    private final Map<String, ContexteUsager> contextes = new HashMap<>();

    private CalculConformiteProphylaxie(Sources sources, LocataireId locataire, LocalDate aujourdhui) {
        this.sources = sources;
        this.locataire = locataire;
        this.aujourdhui = aujourdhui;
        this.regles = sources.regles().toutes(locataire);
    }

    /** Lignes de conformité par règle, triées par code, pour les chirurgies du lot. */
    public static List<ConformiteProphylaxieVue.Regle> calculer(Sources sources, LocataireId locataire, LocalDate aujourdhui,
                                                               LotCasChirurgicauxVue lot) {
        CalculConformiteProphylaxie calcul = new CalculConformiteProphylaxie(sources, locataire, aujourdhui);
        Map<RegleId, Cumul> cumuls = new HashMap<>();
        lot.elements().forEach(cas -> calcul.juger(cas)
                .forEach(cumul -> cumuls.merge(cumul.regle().id(), cumul, CalculConformiteProphylaxie::cumuler)));
        return cumuls.values().stream().sorted(Comparator.comparing(cumul -> cumul.regle().identite().code().valeur()))
                .map(CalculConformiteProphylaxie::ligne).toList();
    }

    private List<Cumul> juger(LotCasChirurgicauxVue.CasChirurgical cas) {
        ActeChirurgical acte = new ActeChirurgical(new ChirurgieId(cas.id()), cas.typeChirurgie(), cas.incisionLe(), cas.finLe());
        LocalDate jour = acte.incisionLe().toLocalDate().plusDays(CibleChirurgicale.FENETRE_MAXIMALE);
        LocalDate jourContexte = jour.isAfter(aujourdhui) ? aujourdhui : jour;
        ContexteUsager contexte = contextes.computeIfAbsent(cas.patientId() + "|" + jourContexte, cle ->
                sources.contexte().contexte(locataire, new PatientRef(cas.patientId()), jourContexte));
        return regles.stream().flatMap(regle -> jugerParRegle(regle, contexte, acte).stream()).toList();
    }

    private Optional<Cumul> jugerParRegle(RegleDepistage regle, ContexteUsager contexte, ActeChirurgical acte) {
        return regle.versionEnVigueurLe(acte.incisionLe().toLocalDate()).flatMap(version -> sources.politiques()
                .politique(version.contenu().strategie()).map(politique -> new Cumul(regle, version.contenu().strategie(),
                        BilanConformite.VIDE.avec(politique.juger(contexte, acte, version.contenu().parametres()).conformite()))));
    }

    /** Les chirurgies sont lues par incision croissante : la stratégie retenue est celle de la dernière version qui a jugé. */
    private static Cumul cumuler(Cumul ancien, Cumul nouveau) {
        BilanConformite somme = new BilanConformite(ancien.bilan().conformes() + nouveau.bilan().conformes(),
                ancien.bilan().nonConformes() + nouveau.bilan().nonConformes(),
                ancien.bilan().sansObjet() + nouveau.bilan().sansObjet());
        return new Cumul(nouveau.regle(), nouveau.strategie(), somme);
    }

    private static ConformiteProphylaxieVue.Regle ligne(Cumul cumul) {
        BilanConformite bilan = cumul.bilan();
        return new ConformiteProphylaxieVue.Regle(cumul.regle().id().valeur(), cumul.regle().identite().code().valeur(),
                cumul.regle().libelles().parLangue(), cumul.strategie().name(), bilan.conformes(), bilan.nonConformes(),
                bilan.sansObjet(), bilan.taux());
    }
}
