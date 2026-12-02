package ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.StatistiquesAlertes;
import ca.vinaitsolution.vinamedic.decision.application.vue.CompteAlertesVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.Cellules;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Rapport des alertes (EF-07) : par règle, le nombre d'alertes de chaque état et le total, alertes devenues nouvelles dans la période. */
@Component
public class SourceAlertesAdaptateur implements SourceRapport {

    static final List<String> ETATS = List.of("NOUVELLE", "VUE", "REPORTEE", "TRAITEE", "IMPERTINENTE");

    private final StatistiquesAlertes statistiques;

    public SourceAlertesAdaptateur(StatistiquesAlertes statistiques) {
        this.statistiques = statistiques;
    }

    @Override
    public TypeRapport type() {
        return TypeRapport.ALERTES;
    }

    @Override
    public List<String> filtres() {
        return List.of("regles");
    }

    @Override
    public List<String> regroupements() {
        return List.of("REGLE");
    }

    @Override
    public TableauRapportVue produire(LocataireId locataire, Execution execution) {
        Map<String, long[]> parRegle = new LinkedHashMap<>();
        Map<String, String> libelles = new LinkedHashMap<>();
        for (CompteAlertesVue compte : statistiques.compter(locataire, execution.periode().du(), execution.periode().au(),
                execution.criteres().filtres().de("regles"))) {
            libelles.putIfAbsent(compte.regle(), Cellules.libelle(compte.libelles(), execution.langue(), compte.regle()));
            parRegle.computeIfAbsent(compte.regle(), regle -> new long[ETATS.size()])[ETATS.indexOf(compte.etat())] += compte.nombre();
        }
        List<TableauRapportVue.Colonne> colonnes = new ArrayList<>(List.of(new TableauRapportVue.Colonne("regle", TableauRapportVue.Nature.TEXTE)));
        ETATS.forEach(etat -> colonnes.add(new TableauRapportVue.Colonne("etat." + etat, TableauRapportVue.Nature.NOMBRE)));
        colonnes.add(new TableauRapportVue.Colonne("total", TableauRapportVue.Nature.NOMBRE));
        return new TableauRapportVue(type().name(), colonnes, parRegle.entrySet().stream().map(entree -> {
            List<String> ligne = new ArrayList<>(List.of(libelles.get(entree.getKey())));
            long total = 0;
            for (long nombre : entree.getValue()) {
                ligne.add(Cellules.nombre(nombre));
                total += nombre;
            }
            ligne.add(Cellules.nombre(total));
            return List.copyOf(ligne);
        }).toList());
    }
}
