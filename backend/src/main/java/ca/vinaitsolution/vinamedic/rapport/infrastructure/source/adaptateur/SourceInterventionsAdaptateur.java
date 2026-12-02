package ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.StatistiquesInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CompteInterventionsVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import org.springframework.context.MessageSource;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.Cellules;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Rapport des interventions et de leur suivi (EF-07 : nombre total, acceptées, refusées…) : par type et par résultat courant, les
 * interventions sans résultat étant « en attente de réponse ».
 */
@Component
public class SourceInterventionsAdaptateur implements SourceRapport {

    static final String EN_ATTENTE = "rapport.valeur.en-attente";

    private final StatistiquesInterventions statistiques;
    private final MessageSource messages;

    public SourceInterventionsAdaptateur(StatistiquesInterventions statistiques, MessageSource messages) {
        this.statistiques = statistiques;
        this.messages = messages;
    }

    @Override
    public TypeRapport type() {
        return TypeRapport.INTERVENTIONS;
    }

    @Override
    public List<String> filtres() {
        return List.of("types");
    }

    @Override
    public List<String> regroupements() {
        return List.of("TYPE_RESULTAT");
    }

    @Override
    public TableauRapportVue produire(LocataireId locataire, Execution execution) {
        String langue = execution.langue();
        String enAttente = messages.getMessage(EN_ATTENTE, null, Locale.forLanguageTag(langue));
        List<CompteInterventionsVue> comptes = statistiques.compter(locataire, execution.periode().du(), execution.periode().au(),
                execution.criteres().filtres().de("types"));
        return new TableauRapportVue(type().name(), List.of(new TableauRapportVue.Colonne("type", TableauRapportVue.Nature.TEXTE),
                new TableauRapportVue.Colonne("resultat", TableauRapportVue.Nature.TEXTE),
                new TableauRapportVue.Colonne("nombre", TableauRapportVue.Nature.NOMBRE)),
                comptes.stream().map(compte -> List.of(Cellules.libelle(compte.type().libelles(), langue, compte.type().code()),
                        compte.resultat().map(resultat -> Cellules.libelle(resultat.libelles(), langue, resultat.code())).orElse(enAttente),
                        Cellules.nombre(compte.nombre()))).toList());
    }
}
