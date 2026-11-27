package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LaboratoireLecture;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CodesObservation;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat des ports du laboratoire, exécuté contre la doublure et contre Spring Data JPA / Hibernate (LSP, ADR 0009). */
public interface LaboratoireRepositoryContrat {

    ResultatRepository resultats();

    ParametresLaboratoireRepository parametres();

    LaboratoireLecture lecture();

    @Test
    default void doitRelireUnResultatDansSonTenantSeulement() {
        // Arrange
        Resultat resultat = LaboratoireFabrique.resultat(new LocataireId(UUID.randomUUID()), new PatientRef(UUID.randomUUID()),
                "L-1");
        resultats().ajouter(resultat);

        // Act
        Optional<Resultat> relu = resultats().parOrigine(resultat.locataire(), resultat.rattachement().origine());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(resultat);
        assertThat(resultats().parOrigine(new LocataireId(UUID.randomUUID()), resultat.rattachement().origine())).isEmpty();
    }

    @Test
    default void doitConserverToutesLesVersionsDansLOrdre() {
        // Arrange
        Resultat resultat = LaboratoireFabrique.resultat(new LocataireId(UUID.randomUUID()), new PatientRef(UUID.randomUUID()),
                "L-2");
        resultats().ajouter(resultat);
        resultat.reviser(resultat.rattachement().patient(), LaboratoireFabrique.versionAuSejour(StatutResultat.FINAL,
                new SejourRef(UUID.randomUUID()), LaboratoireFabrique.RECEPTION.plusSeconds(3600)));
        resultat.reviser(resultat.rattachement().patient(), LaboratoireFabrique.version(StatutResultat.CORRIGE));

        // Act
        resultats().mettreAJour(resultat);

        // Assert
        assertThat(resultats().parOrigine(resultat.locataire(), resultat.rattachement().origine())).get()
                .usingRecursiveComparison().isEqualTo(resultat);
    }

    @Test
    default void doitRefuserUnSecondResultatDeLaMemeOrigine() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        resultats().ajouter(LaboratoireFabrique.resultat(locataire, new PatientRef(UUID.randomUUID()), "L-3"));
        Resultat concurrent = LaboratoireFabrique.resultat(locataire, new PatientRef(UUID.randomUUID()), "L-3");

        // Act & Assert
        assertThatExceptionOfType(ReceptionConcurrente.class).isThrownBy(() -> resultats().ajouter(concurrent));
    }

    @Test
    default void doitDistinguerLeMemeIdentifiantDUnAutreSysteme() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        resultats().ajouter(LaboratoireFabrique.resultat(locataire, patient, "L-4"));
        Resultat autreSysteme = Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire,
                new Resultat.Rattachement(patient, new OrigineResultat("SIL-G", "L-4")),
                LaboratoireFabrique.version(StatutResultat.FINAL));

        // Act
        resultats().ajouter(autreSysteme);

        // Assert
        assertThat(resultats().parOrigine(locataire, new OrigineResultat("SIL-G", "L-4"))).get()
                .extracting(Resultat::id).isEqualTo(autreSysteme.id());
    }

    @Test
    default void doitRendreDesParametresInitiauxAUnTenantQuiNAEncoreRienDesigne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresLaboratoire charges = parametres().charger(locataire);

        // Assert
        assertThat(charges).usingRecursiveComparison().isEqualTo(ParametresLaboratoire.initiaux(locataire));
    }

    @Test
    default void doitRemplacerLaDesignationDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresLaboratoire courants = ParametresLaboratoire.initiaux(locataire);
        courants.designer(new ParametresLaboratoire.Designation(Optional.of(new CatalogueRef(UUID.randomUUID())),
                Optional.empty(), new CodesObservation(List.of("11475-1"))));
        parametres().enregistrer(courants);
        courants.designer(new ParametresLaboratoire.Designation(Optional.empty(),
                Optional.of(new CatalogueRef(UUID.randomUUID())), new CodesObservation(List.of("ORG", "600-7"))));

        // Act
        parametres().enregistrer(courants);

        // Assert
        assertThat(parametres().charger(locataire)).usingRecursiveComparison().isEqualTo(courants);
        assertThat(parametres().charger(new LocataireId(UUID.randomUUID())).designation().codes().codes()).isEmpty();
    }

    @Test
    default void doitListerLesResultatsDuPatientDuPlusRecentAuPlusAncien() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Resultat ancien = LaboratoireFabrique.resultat(locataire, patient, "L-5");
        Resultat recent = Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire,
                new Resultat.Rattachement(patient, new OrigineResultat("SIL-P", "L-6")),
                LaboratoireFabrique.versionAuSejour(StatutResultat.FINAL, new SejourRef(UUID.randomUUID()),
                        Instant.parse("2026-11-03T09:00:00Z")));
        recent.reviser(patient, LaboratoireFabrique.version(StatutResultat.CORRIGE));
        resultats().ajouter(ancien);
        resultats().ajouter(recent);
        resultats().ajouter(LaboratoireFabrique.resultat(locataire, new PatientRef(UUID.randomUUID()), "L-7"));

        // Act
        Page<ResultatVue> page = lecture().resultats(locataire, patient, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.identifiantSource()).isEqualTo("L-6");
            assertThat(vue.versions()).extracting(ResultatVue.VersionVue::numero, ResultatVue.VersionVue::statut)
                    .containsExactly(tuple(1, "FINAL"),
                            tuple(2, "CORRIGE"));
            assertThat(vue.versions().getFirst().sejourId()).isPresent();
            assertThat(vue.versions().getFirst().organismeIds()).hasSize(2).startsWith(LaboratoireFabrique.SARM.valeur());
            assertThat(vue.versions().getLast().typeSpecimenId()).isEqualTo(LaboratoireFabrique.HEMOCULTURE.valeur());
        });
        assertThat(lecture().resultats(new LocataireId(UUID.randomUUID()), patient, new Pagination(1, 10))
                .elements()).isEmpty();
    }
}
