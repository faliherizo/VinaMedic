package ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.Cellules;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Rapport des profils de résistance et des pathogènes ciblés (EF-07) : premiers isolats S, I, R et pourcentage sensible par organisme
 * × antimicrobien (calcul de VM-14) ; le pourcentage reste vide sous le seuil minimal.
 */
@Component
public class SourceResistanceAdaptateur implements SourceRapport {

    private final ResistancesCumulees resistances;

    public SourceResistanceAdaptateur(ResistancesCumulees resistances) {
        this.resistances = resistances;
    }

    @Override
    public TypeRapport type() {
        return TypeRapport.RESISTANCE;
    }

    @Override
    public List<String> filtres() {
        return List.of("organismes", "antimicrobiens");
    }

    @Override
    public List<String> regroupements() {
        return List.of("ORGANISME_ANTIMICROBIEN");
    }

    @Override
    public TableauRapportVue produire(LocataireId locataire, Execution execution) {
        FiltresRapport filtres = execution.criteres().filtres();
        String langue = execution.langue();
        List<List<String>> lignes = resistances.calculer(locataire, execution.periode().du(), execution.periode().au(),
                        new ResistancesCumulees.Filtres(filtres.de("organismes"), filtres.de("antimicrobiens"))).stream()
                .map(profil -> ligne(profil, langue))
                .sorted(Comparator.<List<String>, String>comparing(ligne -> ligne.get(0)).thenComparing(ligne -> ligne.get(1))).toList();
        return new TableauRapportVue(type().name(), List.of(new TableauRapportVue.Colonne("organisme", TableauRapportVue.Nature.TEXTE),
                new TableauRapportVue.Colonne("antimicrobien", TableauRapportVue.Nature.TEXTE),
                new TableauRapportVue.Colonne("sensibles", TableauRapportVue.Nature.NOMBRE),
                new TableauRapportVue.Colonne("intermediaires", TableauRapportVue.Nature.NOMBRE),
                new TableauRapportVue.Colonne("resistants", TableauRapportVue.Nature.NOMBRE),
                new TableauRapportVue.Colonne("pourcentageSensible", TableauRapportVue.Nature.NOMBRE)), lignes);
    }

    private static List<String> ligne(ResistancePublieeVue profil, String langue) {
        return List.of(Cellules.libelle(profil.organisme(), langue, ""), Cellules.libelle(profil.libellesAntimicrobien(), langue,
                profil.antimicrobien()), Integer.toString(profil.comptes().sensibles()), Integer.toString(profil.comptes().intermediaires()),
                Integer.toString(profil.comptes().resistants()), Cellules.decimal(profil.pourcentageSensible()));
    }
}
