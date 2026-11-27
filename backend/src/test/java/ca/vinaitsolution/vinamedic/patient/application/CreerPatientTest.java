package ca.vinaitsolution.vinamedic.patient.application;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.commande.CreerPatientCommande;
import ca.vinaitsolution.vinamedic.patient.application.commande.gestionnaire.CreerPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.validator.CreerPatientValidator;
import ca.vinaitsolution.vinamedic.patient.application.validator.SexeValidator;
import ca.vinaitsolution.vinamedic.patient.application.vue.TypeIdentifiantPatientVue;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.IdentifiantPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.doublure.CataloguesPatientFixes;
import ca.vinaitsolution.vinamedic.patient.doublure.ChiffrementIdentifiantsFactice;
import ca.vinaitsolution.vinamedic.patient.doublure.InstallationsPatientMemoire;
import ca.vinaitsolution.vinamedic.patient.doublure.PatientRepositoryMemoire;
import ca.vinaitsolution.vinamedic.patient.doublure.TypesIdentifiantPatientMemoire;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreerPatientTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-09");
    private static final TypeIdentifiantRef NAS = new TypeIdentifiantRef(UUID.randomUUID());
    private static final TypeIdentifiantRef DOSSIER = new TypeIdentifiantRef(UUID.randomUUID());
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final TypesIdentifiantPatientMemoire types = new TypesIdentifiantPatientMemoire()
            .avec("NAS", new TypeIdentifiantPatientVue(NAS, false, 3, true, true), valeur -> !valeur.endsWith("7"))
            .avec("DOSSIER", new TypeIdentifiantPatientVue(DOSSIER, true, 2, true, false), valeur -> true);
    private final UUID hull = UUID.randomUUID();
    private final PatientRepositoryMemoire patients = new PatientRepositoryMemoire();
    private final CreerPatientGestionnaire creation = new CreerPatientGestionnaire(
            new CreerPatientValidator(types, new InstallationsPatientMemoire().avec(locataire, hull), horloge(),
                    new SexeValidator(new CataloguesPatientFixes(), new CataloguesPatientFixes())), new ChiffrementIdentifiantsFactice(), patients,
            UUID::randomUUID);

    @Test
    void doitCreerUnPatientAvecSesIdentifiantsProteges() {
        // Arrange
        CreerPatientCommande commande = commande(List.of(
                new CreerPatientCommande.Identifiant("NAS", Optional.empty(), "046 454 286"),
                new CreerPatientCommande.Identifiant("DOSSIER", Optional.of(hull), "H-123")));

        // Act
        PatientId id = creation.traiter(commande);

        // Assert
        Patient patient = patients.patients().getFirst();
        assertThat(patient.id()).isEqualTo(id);
        assertThat(patient.identifiants()).extracting(identifiant -> identifiant.protege().valeur().masque().afficher())
                .containsExactly("••••••286", "•••23");
        assertThat(patient.identifiants()).extracting(IdentifiantPatient::protege)
                .allSatisfy(protege -> assertThat(protege.valeur().chiffree().encodee()).doesNotContain("046454286"));
    }

    @Test
    void doitRapporterToutesLesErreursParChemin() {
        // Arrange
        CreerPatientCommande commande = new CreerPatientCommande(locataire, " ", "Jeanne", AUJOURDHUI.plusDays(1),
                List.of(new CreerPatientCommande.Identifiant("INCONNU", Optional.empty(), "1"),
                        new CreerPatientCommande.Identifiant("NAS", Optional.of(UUID.randomUUID()), "046454287"),
                        new CreerPatientCommande.Identifiant("DOSSIER", Optional.empty(), "H-1")), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("nom", "patient.nom.invalide"),
                        new ErreurChamp("dateNaissance", "patient.date-naissance.future"),
                        new ErreurChamp("identifiants[0].codeType", "patient.identifiant.type-inconnu"),
                        new ErreurChamp("identifiants[1].valeur", "referentiel.identifiant.valeur-invalide"),
                        new ErreurChamp("identifiants[1].installation", "patient.identifiant.installation-interdite"),
                        new ErreurChamp("identifiants[2].installation", "patient.identifiant.installation-requise"));
    }

    @Test
    void doitRefuserUneInstallationInconnueDuTenant() {
        // Arrange
        CreerPatientCommande commande = commande(List.of(
                new CreerPatientCommande.Identifiant("DOSSIER", Optional.of(UUID.randomUUID()), "H-123")));

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("identifiants[0].installation",
                        "patient.identifiant.installation-inconnue"));
    }

    @Test
    void doitCreerUnPatientSansIdentifiant() {
        // Act
        creation.traiter(commande(List.of()));

        // Assert
        assertThat(patients.patients()).singleElement().extracting(Patient::identifiants).asList().isEmpty();
    }

    @Test
    void doitMasquerLesIdentifiantsDansLesTracesDeLaCommande() {
        // Arrange
        CreerPatientCommande.Identifiant saisi = new CreerPatientCommande.Identifiant("NAS", Optional.empty(),
                "046454286");

        // Act
        String trace = saisi.toString();

        // Assert
        assertThat(trace).doesNotContain("046454286");
    }

    private CreerPatientCommande commande(List<CreerPatientCommande.Identifiant> identifiants) {
        return new CreerPatientCommande(locataire, "Tremblay", "Jeanne", LocalDate.parse("1985-04-12"), identifiants, Optional.empty());
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-09T15:00:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return AUJOURDHUI;
            }
        };
    }
}
