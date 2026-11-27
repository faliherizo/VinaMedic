package ca.vinaitsolution.vinamedic.parcours.domaine;

import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** ST-20, ADR 0032 : âge en années révolues au jour de l'admission ; naissance future ou trop ancienne : âge inconnu. */
class ProfilAdmissionTest {

    private static final LocalDateTime ADMISSION = LocalDateTime.parse("2026-10-05T08:00");
    private static final Optional<CodeSource> FEMININ = Optional.of(new CodeSource("CLINIBASE", "F"));

    @ParameterizedTest
    @CsvSource({"1940-05-10, 86", "1940-10-05, 86", "1940-10-06, 85", "2026-10-05, 0", "1876-10-05, 150"})
    void doitCalculerLAgeEnAnneesRevoluesAuJourDeLAdmission(String naissance, int attendu) {
        // Act
        ProfilAdmission profil = ProfilAdmission.aLAdmission(FEMININ, Optional.of(LocalDate.parse(naissance)), ADMISSION);

        // Assert
        assertThat(profil).isEqualTo(new ProfilAdmission(FEMININ, Optional.of(attendu)));
    }

    @ParameterizedTest
    @CsvSource({"2026-10-06", "1875-10-05"})
    void doitTenirPourInconnuLAgeDUneNaissanceFutureOuTropAncienne(String naissance) {
        // Act
        ProfilAdmission profil = ProfilAdmission.aLAdmission(FEMININ, Optional.of(LocalDate.parse(naissance)), ADMISSION);

        // Assert
        assertThat(profil.age()).isEmpty();
    }

    @Test
    void doitGarderUnProfilInconnuSansDonneeTransmise() {
        // Act
        ProfilAdmission profil = ProfilAdmission.aLAdmission(Optional.empty(), Optional.empty(), ADMISSION);

        // Assert
        assertThat(profil).isEqualTo(ProfilAdmission.INCONNU);
    }

    @ParameterizedTest
    @CsvSource({"-1", "151"})
    void doitRefuserUnAgeHorsBornes(int age) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProfilAdmission(Optional.empty(), Optional.of(age)));
    }
}
