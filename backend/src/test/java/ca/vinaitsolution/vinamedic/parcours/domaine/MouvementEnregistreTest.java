package ca.vinaitsolution.vinamedic.parcours.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.evenement.MouvementEnregistre;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Événement publié à chaque admission ou transfert (ST-05) : toutes ses parties sont obligatoires. */
class MouvementEnregistreTest {

    @ParameterizedTest
    @MethodSource("nullites")
    void doitRefuserUneValeurObligatoireAbsente(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> nullites() {
        UUID id = UUID.randomUUID();
        LocataireId locataire = new LocataireId(id);
        MouvementEnregistre.Sujet sujet = new MouvementEnregistre.Sujet(id, id, id);
        LocalDateTime moment = LocalDateTime.parse("2026-11-02T08:30");
        return Stream.of(() -> new MouvementEnregistre.Sujet(null, id, id), () -> new MouvementEnregistre.Sujet(id, null, id),
                () -> new MouvementEnregistre.Sujet(id, id, null), () -> new MouvementEnregistre(null, sujet, "ADMISSION", moment),
                () -> new MouvementEnregistre(locataire, null, "ADMISSION", moment),
                () -> new MouvementEnregistre(locataire, sujet, null, moment),
                () -> new MouvementEnregistre(locataire, sujet, "ADMISSION", null));
    }
}
