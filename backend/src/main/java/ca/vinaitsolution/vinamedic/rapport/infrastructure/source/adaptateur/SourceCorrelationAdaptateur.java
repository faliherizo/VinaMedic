package ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConsommationAntimicrobiens;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LigneConsommationVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.IsolatsOrganismeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.RapportTropVolumineux;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.Correlation;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.Granularite;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PointCorrelation;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.Cellules;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Corrélations (EF-27, ADR 0056) : par niveau (installation ou unité) et par période (mois ou trimestre), DOT pour 1 000
 * jours-présence, % R regroupé au premier isolat (seuil de publication respecté) et incidence des organismes événements (ex.
 * <i>C. difficile</i>) pour 10 000 jours-présence ; coefficients de Pearson sur les points complets.
 */
@Component
public class SourceCorrelationAdaptateur implements SourceRapport {

    static final List<String> FILTRES = List.of("installations", "unites", "molecules", "classesAtc", "organismes", "antimicrobiens",
            "evenements");
    static final List<String> REGROUPEMENTS = List.of("INSTALLATION_TRIMESTRE", "INSTALLATION_MOIS", "UNITE_TRIMESTRE", "UNITE_MOIS");
    static final int PERIODES_MAXIMALES = 12;
    static final int NIVEAUX_MAXIMAUX = 10;
    private static final BigDecimal CENT = BigDecimal.valueOf(100);
    private static final BigDecimal DIX_MILLE = BigDecimal.valueOf(10_000);
    private static final List<TableauRapportVue.Colonne> COLONNES = List.of(
            new TableauRapportVue.Colonne("niveau", TableauRapportVue.Nature.TEXTE),
            new TableauRapportVue.Colonne("periode", TableauRapportVue.Nature.TEXTE),
            new TableauRapportVue.Colonne("dotPour1000", TableauRapportVue.Nature.NOMBRE),
            new TableauRapportVue.Colonne("pourcentageResistant", TableauRapportVue.Nature.NOMBRE),
            new TableauRapportVue.Colonne("incidencePour10000", TableauRapportVue.Nature.NOMBRE),
            new TableauRapportVue.Colonne("joursPresence", TableauRapportVue.Nature.NOMBRE));

    private final ConsommationAntimicrobiens consommation;
    private final ResistancesCumulees resistances;

    public SourceCorrelationAdaptateur(ConsommationAntimicrobiens consommation, ResistancesCumulees resistances) {
        this.consommation = consommation;
        this.resistances = resistances;
    }

    /** Mesures d'un point : consommation, % R et incidence, chacune absente si non calculable. */
    private record Mesures(Optional<BigDecimal> consommation, Optional<BigDecimal> resistance, Optional<BigDecimal> incidence) {
    }

    /** Ce que chaque tranche reprend de la demande : tenant, filtres et axe du niveau. */
    private record Demande(LocataireId locataire, FiltresRapport filtres, String axe) {
    }

    @Override
    public TypeRapport type() {
        return TypeRapport.CORRELATION;
    }

    @Override
    public List<String> filtres() {
        return FILTRES;
    }

    @Override
    public List<String> regroupements() {
        return REGROUPEMENTS;
    }

    @Override
    public TableauRapportVue produire(LocataireId locataire, Execution execution) {
        String regroupement = execution.criteres().regroupement().orElse(REGROUPEMENTS.getFirst());
        Granularite granularite = regroupement.endsWith("MOIS") ? Granularite.MOIS : Granularite.TRIMESTRE;
        List<PeriodeRapport> tranches = execution.periode().tranches(granularite);
        if (tranches.size() > PERIODES_MAXIMALES) {
            throw new RapportTropVolumineux();
        }
        Demande demande = new Demande(locataire, execution.criteres().filtres(), regroupement.startsWith("UNITE") ? "UNITE" : "INSTALLATION");
        List<List<String>> lignes = new ArrayList<>();
        List<Mesures> points = new ArrayList<>();
        for (PeriodeRapport tranche : tranches) {
            for (LigneConsommationVue ligne : niveaux(demande, tranche)) {
                Mesures mesures = mesurer(demande, tranche, ligne);
                points.add(mesures);
                lignes.add(List.of(Cellules.lieu(lieu(demande, ligne)), granularite.libelle(tranche.du()), Cellules.decimal(mesures.consommation()),
                        Cellules.decimal(mesures.resistance()), Cellules.decimal(mesures.incidence()), Cellules.nombre(ligne.joursPresence())));
            }
        }
        return new TableauRapportVue(type().name(), COLONNES, lignes, List.of(
                synthese("consommation-resistance", correlation(points, Mesures::resistance)),
                synthese("consommation-evenements", correlation(points, Mesures::incidence))));
    }

    /** Niveaux de la tranche ayant des jours-présence, au plus dix (sinon 422 : resserrer les filtres). */
    private List<LigneConsommationVue> niveaux(Demande demande, PeriodeRapport tranche) {
        FiltresRapport filtres = demande.filtres();
        List<LigneConsommationVue> niveaux = consommation.calculer(demande.locataire(), new CriteresConsommationVue(tranche.du(), tranche.au(),
                filtres.de("installations"), filtres.de("unites"), filtres.de("molecules"), filtres.de("classesAtc"), Set.of(),
                List.of(demande.axe()))).lignes().stream().filter(ligne -> lieu(demande, ligne).isPresent() && ligne.joursPresence() > 0)
                .toList();
        if (niveaux.size() > NIVEAUX_MAXIMAUX) {
            throw new RapportTropVolumineux();
        }
        return niveaux;
    }

    private static Optional<LieuConsommationVue> lieu(Demande demande, LigneConsommationVue ligne) {
        return "UNITE".equals(demande.axe()) ? ligne.unite() : ligne.installation();
    }

    private Mesures mesurer(Demande demande, PeriodeRapport tranche, LigneConsommationVue ligne) {
        String niveau = lieu(demande, ligne).orElseThrow().id().toString();
        ResistancesCumulees.Perimetre perimetre = "UNITE".equals(demande.axe()) ? new ResistancesCumulees.Perimetre(Set.of(), Set.of(niveau))
                : new ResistancesCumulees.Perimetre(Set.of(niveau), Set.of());
        FiltresRapport filtres = demande.filtres();
        Optional<BigDecimal> resistance = pourcentageResistant(resistances.calculer(demande.locataire(), tranche.du(), tranche.au(),
                new ResistancesCumulees.Filtres(filtres.de("organismes"), filtres.de("antimicrobiens"), perimetre)));
        Optional<BigDecimal> incidence = filtres.de("evenements").isEmpty() ? Optional.empty()
                : Optional.of(incidence(resistances.isolats(demande.locataire(), tranche.du(), tranche.au(),
                new ResistancesCumulees.Filtres(filtres.de("evenements"), Set.of(), perimetre)), ligne.joursPresence()));
        return new Mesures(ligne.indicateurs().dotPour1000(), resistance, incidence);
    }

    /** % R regroupé ; non calculable sans isolat testé ou si une case n'atteint pas le seuil de publication du tenant (VM-14). */
    private static Optional<BigDecimal> pourcentageResistant(List<ResistancePublieeVue> profils) {
        long testes = profils.stream().mapToLong(profil -> (long) profil.comptes().sensibles() + profil.comptes().intermediaires()
                + profil.comptes().resistants()).sum();
        if (testes == 0 || profils.stream().anyMatch(profil -> profil.pourcentageSensible().isEmpty())) {
            return Optional.empty();
        }
        long resistants = profils.stream().mapToLong(profil -> profil.comptes().resistants()).sum();
        return Optional.of(BigDecimal.valueOf(resistants).multiply(CENT).divide(BigDecimal.valueOf(testes), 2, RoundingMode.HALF_UP));
    }

    private static BigDecimal incidence(List<IsolatsOrganismeVue> isolats, long joursPresence) {
        long nombre = isolats.stream().mapToLong(IsolatsOrganismeVue::isolats).sum();
        return BigDecimal.valueOf(nombre).multiply(DIX_MILLE).divide(BigDecimal.valueOf(joursPresence), 2, RoundingMode.HALF_UP);
    }

    private static Correlation correlation(List<Mesures> points, java.util.function.Function<Mesures, Optional<BigDecimal>> mesure) {
        return Correlation.de(points.stream().filter(point -> point.consommation().isPresent() && mesure.apply(point).isPresent())
                .map(point -> new PointCorrelation(point.consommation().orElseThrow().doubleValue(),
                        mesure.apply(point).orElseThrow().doubleValue())).toList());
    }

    private static TableauRapportVue.Synthese synthese(String code, Correlation correlation) {
        return new TableauRapportVue.Synthese(code, correlation.coefficient().map(BigDecimal::toPlainString), correlation.points());
    }
}
