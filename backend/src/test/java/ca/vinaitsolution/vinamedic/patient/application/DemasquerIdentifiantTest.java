package ca.vinaitsolution.vinamedic.patient.application;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.requete.DemasquerIdentifiantRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.DemasquerIdentifiantGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentifiantProtegeVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.TypeIdentifiantPatientVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.ValeurDemasqueeVue;
import ca.vinaitsolution.vinamedic.patient.domaine.evenement.IdentifiantDemasque;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.doublure.ChiffrementIdentifiantsFactice;
import ca.vinaitsolution.vinamedic.patient.doublure.TypesIdentifiantPatientMemoire;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class DemasquerIdentifiantTest {

    private static final TypeIdentifiantRef NAS = new TypeIdentifiantRef(UUID.randomUUID());
    private static final TypeIdentifiantRef NAM = new TypeIdentifiantRef(UUID.randomUUID());
    private static final TypeIdentifiantRef RETIRE = new TypeIdentifiantRef(UUID.randomUUID());
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ChiffrementIdentifiantsFactice chiffrement = new ChiffrementIdentifiantsFactice();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final DemasquerIdentifiantRequete.Cible cible = new DemasquerIdentifiantRequete.Cible(
            new PatientId(UUID.randomUUID()), new IdentifiantPatientId(UUID.randomUUID()));

    @Test
    void doitConsignerPuisRendreLaValeur() {
        // Arrange
        DemasquerIdentifiantGestionnaire demasquage = gestionnaire(NAS);

        // Act
        Optional<ValeurDemasqueeVue> valeur = demasquage.traiter(requete(Optional.of("Vérification SI-SPIN")));

        // Assert
        assertThat(valeur).contains(new ValeurDemasqueeVue("046454286"));
        assertThat(publies).containsExactly(new IdentifiantDemasque(locataire, new Acteur("conseillere"),
                cible.patient().valeur(), cible.identifiant().valeur(), Optional.of("Vérification SI-SPIN")));
    }

    @Test
    void doitExigerUnMotifSansRienConsigner() {
        // Arrange
        DemasquerIdentifiantGestionnaire demasquage = gestionnaire(NAS);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> demasquage.traiter(
                requete(Optional.of("  "))));
    }

    @Test
    void doitDemasquerSansMotifQuandLeTypeNeLExigePas() {
        // Arrange
        DemasquerIdentifiantGestionnaire demasquage = gestionnaire(NAM);

        // Act
        Optional<ValeurDemasqueeVue> valeur = demasquage.traiter(requete(Optional.empty()));

        // Assert
        assertThat(valeur).isPresent();
        assertThat(publies).singleElement().extracting(evenement -> ((IdentifiantDemasque) evenement).motif())
                .isEqualTo(Optional.empty());
    }

    @Test
    void doitExigerUnMotifQuandLeTypeEstIntrouvable() {
        // Arrange
        DemasquerIdentifiantGestionnaire demasquage = gestionnaire(RETIRE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> demasquage.traiter(
                requete(Optional.empty())));
    }

    @Test
    void doitNeRienRendrePourUnIdentifiantInconnu() {
        // Arrange
        DemasquerIdentifiantGestionnaire demasquage = new DemasquerIdentifiantGestionnaire(
                (loc, patient, identifiant) -> Optional.empty(), types(), chiffrement, publies::add);

        // Act
        Optional<ValeurDemasqueeVue> valeur = demasquage.traiter(requete(Optional.of("motif valable")));

        // Assert
        assertThat(valeur).isEmpty();
        assertThat(publies).isEmpty();
    }

    private DemasquerIdentifiantGestionnaire gestionnaire(TypeIdentifiantRef type) {
        IdentifiantProtegeVue protege = new IdentifiantProtegeVue(type, chiffrement.chiffrer(locataire, type,
                "046454286"));
        return new DemasquerIdentifiantGestionnaire((loc, patient, identifiant) -> Optional.of(protege), types(),
                chiffrement, publies::add);
    }

    private static TypesIdentifiantPatientMemoire types() {
        return new TypesIdentifiantPatientMemoire()
                .avec("NAS", new TypeIdentifiantPatientVue(NAS, false, 3, true, true), valeur -> true)
                .avec("NAM", new TypeIdentifiantPatientVue(NAM, false, 3, true, false), valeur -> true);
    }

    private DemasquerIdentifiantRequete requete(Optional<String> motif) {
        return new DemasquerIdentifiantRequete(locataire, new Acteur("conseillere"), cible, motif);
    }
}
