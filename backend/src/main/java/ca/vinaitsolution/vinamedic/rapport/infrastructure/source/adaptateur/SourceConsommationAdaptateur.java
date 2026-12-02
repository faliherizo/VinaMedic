package ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConsommationAntimicrobiens;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.IndicateursConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LigneConsommationVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.Cellules;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Rapport de consommation (EF-07, DV-2.4) : DDD, DOT, LOT et leurs taux pour 1 000 jours-présence, triés par antibiotique, classe
 * ATC, unité ou installation ; le calcul de VM-07 (ADR 0047), lu par son port publié.
 */
@Component
public class SourceConsommationAdaptateur implements SourceRapport {

    static final List<String> FILTRES = List.of("installations", "unites", "molecules", "classesAtc");
    static final List<String> REGROUPEMENTS = List.of("MOLECULE", "CLASSE_ATC", "UNITE", "INSTALLATION");
    private static final List<String> MESURES = List.of("ddd", "dot", "lot", "dddPour1000", "dotPour1000", "lotPour1000", "joursPresence");

    private final ConsommationAntimicrobiens consommation;

    public SourceConsommationAdaptateur(ConsommationAntimicrobiens consommation) {
        this.consommation = consommation;
    }

    @Override
    public TypeRapport type() {
        return TypeRapport.CONSOMMATION;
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
        String axe = execution.criteres().regroupement().orElse(REGROUPEMENTS.getFirst());
        FiltresRapport filtres = execution.criteres().filtres();
        ConsommationVue calcul = consommation.calculer(locataire, new CriteresConsommationVue(execution.periode().du(),
                execution.periode().au(), filtres.de("installations"), filtres.de("unites"), filtres.de("molecules"),
                filtres.de("classesAtc"), Set.of(), List.of(axe)));
        List<TableauRapportVue.Colonne> colonnes = new ArrayList<>(List.of(new TableauRapportVue.Colonne(axe.toLowerCase(java.util.Locale.ROOT),
                TableauRapportVue.Nature.TEXTE)));
        MESURES.forEach(mesure -> colonnes.add(new TableauRapportVue.Colonne(mesure, TableauRapportVue.Nature.NOMBRE)));
        return new TableauRapportVue(type().name(), colonnes, calcul.lignes().stream()
                .map(ligne -> ligne(ligne, axe, execution.langue())).toList());
    }

    private static List<String> ligne(LigneConsommationVue ligne, String axe, String langue) {
        IndicateursConsommationVue indicateurs = ligne.indicateurs();
        return List.of(dimension(ligne, axe, langue), Cellules.decimal(indicateurs.ddd()), Cellules.nombre(indicateurs.dot()),
                Cellules.nombre(indicateurs.lot()), Cellules.decimal(indicateurs.dddPour1000()), Cellules.decimal(indicateurs.dotPour1000()),
                Cellules.decimal(indicateurs.lotPour1000()), Cellules.nombre(ligne.joursPresence()));
    }

    private static String dimension(LigneConsommationVue ligne, String axe, String langue) {
        return switch (axe) {
            case "MOLECULE" -> ligne.molecule().map(molecule -> Cellules.libelle(molecule.libelles(), langue, molecule.code())).orElse("");
            case "CLASSE_ATC" -> ligne.classeAtc().orElse("");
            case "UNITE" -> lieu(ligne.unite());
            default -> lieu(ligne.installation());
        };
    }

    private static String lieu(Optional<LieuConsommationVue> lieu) {
        return lieu.map(trouve -> trouve.nom().or(trouve::code).orElse(trouve.id().toString())).orElse("");
    }
}
