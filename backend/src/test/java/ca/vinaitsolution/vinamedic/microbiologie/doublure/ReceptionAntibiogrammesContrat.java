package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ReceptionAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Contrat du port publié {@code ReceptionAntibiogrammes}, exécuté contre la doublure d'{@code integration} et contre l'adaptateur
 * (LSP) : un groupe sans sensibilité (hématologie, culture sans antibiogramme) est toujours accepté sans effet ni refus.
 */
public interface ReceptionAntibiogrammesContrat {

    ReceptionAntibiogrammes reception();

    /** Le tenant de l'essai, pour lequel l'implémentation a été préparée. */
    LocataireId tenant();

    @Test
    default void doitAccepterUnGroupeSansSensibilite() {
        // Arrange
        AntibiogrammesRecusVue hematologie = new AntibiogrammesRecusVue("SIL-P", "H-1", "FINAL",
                AntibiogrammeFabrique.INSTALLATION.toString(), List.of(new AntibiogrammesRecusVue.Observation("718-7", "", "98",
                "g/L", "L", "")), Optional.empty());

        // Act & Assert
        assertThatNoException().isThrownBy(() -> reception().recevoir(tenant(), hematologie));
    }

    @Test
    default void doitAccepterUnObrEnfantSansSensibilite() {
        // Arrange
        AntibiogrammesRecusVue enfant = new AntibiogrammesRecusVue("SIL-P", "H-1-ATB", "PRELIMINAIRE",
                AntibiogrammeFabrique.INSTALLATION.toString(), List.of(), Optional.of(new AntibiogrammesRecusVue.Parent("H-1", "1",
                "")));

        // Act & Assert
        assertThatNoException().isThrownBy(() -> reception().recevoir(tenant(), enfant));
    }
}
