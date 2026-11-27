package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports de la pharmacie, exécuté contre la doublure et contre Spring Data JPA / Hibernate (LSP, ADR 0009). */
public interface AntimicrobienRepositoryContrat {

    AntimicrobienRepository antimicrobiens();

    AntimicrobienLecture lecture();

    @Test
    default void doitRelireUnAntimicrobienHistoriseDansSonTenantSeulement() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "PIP-TAZO");
        antimicrobiens().ajouter(antimicrobien);

        // Act
        Optional<Antimicrobien> relu = antimicrobiens().parId(antimicrobien.locataire(), antimicrobien.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antimicrobien);
        assertThat(antimicrobiens().parId(new LocataireId(UUID.randomUUID()), antimicrobien.id())).isEmpty();
    }

    @Test
    default void doitRetrouverUnAntimicrobienParSonCodeDansSonTenantSeulement() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "VANCO");
        antimicrobiens().ajouter(antimicrobien);

        // Act
        Optional<Antimicrobien> relu = antimicrobiens().parCode(antimicrobien.locataire(), new CodeAntimicrobien("VANCO"));

        // Assert
        assertThat(relu).get().extracting(Antimicrobien::id).isEqualTo(antimicrobien.id());
        assertThat(antimicrobiens().parCode(new LocataireId(UUID.randomUUID()), new CodeAntimicrobien("VANCO"))).isEmpty();
        assertThat(antimicrobiens().parCode(antimicrobien.locataire(), new CodeAntimicrobien("MERO"))).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(locataire, "MERO"));
        Antimicrobien doublon = AntimicrobienFabrique.antimicrobien(locataire, "MERO");

        // Act & Assert
        assertThatExceptionOfType(CodeAntimicrobienDejaUtilise.class).isThrownBy(() -> antimicrobiens().ajouter(doublon));
    }

    @Test
    default void doitAdmettreLeMemeCodeDansUnAutreTenant() {
        // Arrange
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "CEFTRI"));
        Antimicrobien voisin = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "CEFTRI");

        // Act
        antimicrobiens().ajouter(voisin);

        // Assert
        assertThat(antimicrobiens().parId(voisin.locataire(), voisin.id())).isPresent();
    }

    @Test
    default void doitConserverLHistoriqueEtLaNouvelleDescriptionApresMiseAJour() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "CEFAZ");
        antimicrobiens().ajouter(antimicrobien);
        Antimicrobien modifie = antimicrobiens().parId(antimicrobien.locataire(), antimicrobien.id()).orElseThrow();
        modifie.decrire(AntimicrobienFabrique.description("CFZ", "J01DB04"));
        modifie.definirDdd(AntimicrobienFabrique.ddd("IV", "3", LocalDate.parse("2027-01-01")));
        modifie.retirerDeLaSurveillance(LocalDate.parse("2026-06-01"));

        // Act
        antimicrobiens().mettreAJour(modifie);

        // Assert
        Antimicrobien relu = antimicrobiens().parId(antimicrobien.locataire(), antimicrobien.id()).orElseThrow();
        assertThat(relu).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(modifie);
        assertThat(relu.ddd()).hasSize(4);
        assertThat(relu.estSousSurveillanceLe(LocalDate.parse("2026-06-01"))).isFalse();
    }

    @Test
    default void doitListerParCodeAvecLEtatALaDateDeReference() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(locataire, "VANCO"));
        antimicrobiens().ajouter(AntimicrobienFabrique.historise(locataire, "AMOX"));
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(locataire, "MERO"));
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "AAA"));

        // Act
        Page<AntimicrobienVue> page = lecture().lister(locataire, LocalDate.parse("2024-06-30"), new Pagination(1, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(AntimicrobienVue::code).containsExactly("AMOX", "MERO");
        AntimicrobienVue amox = page.elements().getFirst();
        assertThat(amox.estSousSurveillance()).isTrue();
        assertThat(amox.classeAtc()).isEqualTo("J01CR");
        assertThat(amox.dddEnVigueur()).containsExactly(
                new DddVue("IV", new BigDecimal("14"), "g", AntimicrobienFabrique.REVISION_2019),
                new DddVue("PO", new BigDecimal("2"), "g", AntimicrobienFabrique.REVISION_2019));
        assertThat(amox.historiqueDdd()).hasSize(3);
        assertThat(amox.surveillances()).hasSize(2);
        assertThat(lecture().lister(locataire, LocalDate.parse("2024-06-30"), new Pagination(2, 2)).elements())
                .extracting(AntimicrobienVue::code).containsExactly("VANCO");
    }
}
