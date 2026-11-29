package ca.vinaitsolution.vinamedic.suivi.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.StaticMessageSource;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Cellules de l'export Excel d'une liste (EF-17, CA-6) : nombres en nombres, libellé dans la langue de la requête, vides permis. */
class ListeTravailXlsxAdaptateurTest {

    private final UUID usager = UUID.randomUUID();

    @AfterEach
    void retablirLaLangue() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void doitEcrireLesValeursDUnUsagerCompletDansLaLangueDeLaRequete() {
        // Arrange
        LocaleContextHolder.setLocale(Locale.forLanguageTag("en-CA"));
        UsagerListeVue complet = new UsagerListeVue(usager, "PORTEE", Optional.of(new UsagerListeVue.EntreeVue(2, Optional.of("Revoir"),
                Instant.EPOCH)), Optional.of(new UsagerListeVue.SejourVue(UUID.randomUUID(), UUID.randomUUID(),
                new UsagerListeVue.Lieu(Optional.of(UUID.fromString("5e090000-0000-4000-8000-0000000000c1")),
                        Optional.of(LocalDateTime.parse("2026-11-10T09:00"))),
                new UsagerListeVue.Periode(LocalDateTime.parse("2026-11-10T09:00"), Optional.of(LocalDateTime.parse("2026-11-12T09:00")), 2),
                new UsagerListeVue.Clinique(Optional.of(new UsagerListeVue.CodeVue("MED", Map.of("fr-CA", "Médecine", "en-CA", "Medicine"))),
                        Optional.of(new UsagerListeVue.MedecinVue("MD-1", " ")),
                        Optional.of(new UsagerListeVue.CodeVue("PNEU", Map.of("fr-CA", "Pneumonie"))), Optional.of("F"), Optional.of(80)))),
                new UsagerListeVue.AlertesVue(2, 1, Optional.of("P1"), Optional.of(1)),
                Optional.of(new UsagerListeVue.SuiviVue(Optional.of("Dre Collègue"), Instant.EPOCH)));

        // Act
        List<Object> cellules = ListeTravailXlsxAdaptateur.cellules(complet);

        // Assert
        assertThat(cellules).containsExactly(usager.toString(), "PORTEE", "5e090000-0000-4000-8000-0000000000c1", "2026-11-10T09:00",
                "2026-11-10T09:00", "2026-11-12T09:00", 2L, "Medicine", "MD-1", "Pneumonie", "F", 80, 2, 1, "P1", "Dre Collègue",
                "Revoir");
    }

    @Test
    void doitLaisserVidesLesValeursDUnUsagerSansSejourNiSuivi() {
        // Arrange
        UsagerListeVue vide = new UsagerListeVue(usager, "AJOUTE", Optional.empty(), Optional.empty(), UsagerListeVue.AlertesVue.AUCUNE,
                Optional.empty());

        // Act
        List<Object> cellules = ListeTravailXlsxAdaptateur.cellules(vide);

        // Assert
        assertThat(cellules).containsExactly(usager.toString(), "AJOUTE", "", "", "", "", "", "", "", "", "", "", 0, 0, "", "", "");
    }

    @Test
    void doitTransformerUneErreurDEcritureEnErreurNonVerifiee() {
        // Arrange
        ListeTravailXlsxAdaptateur.Ecriture enPanne = sortie -> {
            throw new java.io.IOException("disque plein");
        };

        // Act & Assert
        assertThatThrownBy(() -> ListeTravailXlsxAdaptateur.octets(enPanne)).isInstanceOf(java.io.UncheckedIOException.class);
    }

    @Test
    void doitProduireUnClasseurAvecUneLigneParUsager() {
        // Arrange
        StaticMessageSource messages = new StaticMessageSource();
        messages.setUseCodeAsDefaultMessage(true);
        ListeTravailXlsxAdaptateur adaptateur = new ListeTravailXlsxAdaptateur(messages);

        // Act
        byte[] classeur = adaptateur.produire("Liste", List.of(new UsagerListeVue(usager, "AJOUTE", Optional.empty(), Optional.empty(),
                UsagerListeVue.AlertesVue.AUCUNE, Optional.empty())));

        // Assert
        assertThat(classeur).startsWith((byte) 0x50, (byte) 0x4B);
        assertThat(adaptateur.format()).isEqualTo("xlsx");
    }
}
