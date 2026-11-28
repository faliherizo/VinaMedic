package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Une molécule de la fenêtre : jours (DOT), administrations, DDD au centième si calculables, premier et dernier jour, voies. */
public record MoleculeFenetreVue(MoleculeConsommationVue molecule, long jours, long administrations, Optional<BigDecimal> ddd,
                                 long administrationsSansDdd, LocalDate premierJour, LocalDate dernierJour, List<String> voies) {

    public MoleculeFenetreVue {
        voies = List.copyOf(voies);
    }
}
