package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.parcours.application.vue.AxeSejourVue;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Axes de ventilation du séjour (ST-16 b) : stratégies fermées du code, toute autre valeur refusée. */
class AxeSejourTest {

    @Test
    void doitReconnaitreUnAxeDuCode() {
        // Act
        AxeSejourVue axe = new AxeSejourVue("MEDECIN");

        // Assert
        assertThat(axe).isEqualTo(AxeSejourVue.MEDECIN);
    }

    @Test
    void doitRefuserUnAxeInconnu() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new AxeSejourVue("UNITE"));
    }
}
