package ca.vinaitsolution.vinamedic.rapport.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** Source de rapport des essais : rend un nombre fixé de lignes et retient chaque exécution reçue. */
public final class SourceFixe implements SourceRapport {

    private final TypeRapport type;
    private final int lignes;
    private final List<Execution> executions = new ArrayList<>();

    public SourceFixe(TypeRapport type, int lignes) {
        this.type = type;
        this.lignes = lignes;
    }

    @Override
    public TypeRapport type() {
        return type;
    }

    @Override
    public List<String> filtres() {
        return List.of("unites", "molecules");
    }

    @Override
    public List<String> regroupements() {
        return List.of("MOLECULE", "UNITE");
    }

    @Override
    public TableauRapportVue produire(LocataireId locataire, Execution execution) {
        executions.add(execution);
        return new TableauRapportVue(type.name(), List.of(new TableauRapportVue.Colonne("molecule", TableauRapportVue.Nature.TEXTE),
                new TableauRapportVue.Colonne("ddd", TableauRapportVue.Nature.NOMBRE)),
                IntStream.range(0, lignes).mapToObj(rang -> List.of("M" + rang, Integer.toString(rang))).toList());
    }

    public List<Execution> executions() {
        return List.copyOf(executions);
    }
}
