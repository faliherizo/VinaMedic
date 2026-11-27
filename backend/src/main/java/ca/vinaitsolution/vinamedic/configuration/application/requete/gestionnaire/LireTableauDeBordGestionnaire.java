package ca.vinaitsolution.vinamedic.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.configuration.application.requete.LireTableauDeBordRequete;
import ca.vinaitsolution.vinamedic.configuration.application.vue.TableauDeBordVue;
import ca.vinaitsolution.vinamedic.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinamedic.configuration.domaine.port.TableauDeBordRepository;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.IndicateurTableau;

import java.util.Arrays;
import java.util.Optional;

/** Composition du tableau de bord pour son administration : retenus, disponibles, provenance (défaut du code ou tenant). */
public class LireTableauDeBordGestionnaire {

    private final TableauDeBordRepository tableaux;

    public LireTableauDeBordGestionnaire(TableauDeBordRepository tableaux) {
        this.tableaux = tableaux;
    }

    public Optional<TableauDeBordVue> traiter(LireTableauDeBordRequete requete) {
        Optional<TableauDeBord> enregistre = tableaux.charger(requete.locataire());
        TableauDeBord tableau = enregistre.orElseGet(() -> TableauDeBord.parDefaut(requete.locataire()));
        return Optional.of(new TableauDeBordVue(tableau.indicateurs().stream().map(Enum::name).toList(),
                Arrays.stream(IndicateurTableau.values()).map(Enum::name).toList(), enregistre.isEmpty()));
    }
}
