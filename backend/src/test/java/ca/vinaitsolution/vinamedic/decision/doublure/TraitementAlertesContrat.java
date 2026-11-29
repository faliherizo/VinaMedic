package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.EtatAlerteIncompatible;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.TraitementAlerteInterdit;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.function.Supplier;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat du port publié {@code TraitementAlertes} (VM-12, ADR 0052), exécuté contre les doublures en mémoire de decision et contre
 * l'adaptateur réel sur PostgreSQL (LSP) : l'alerte ouverte de l'usager passe à « traitée » ; autre usager, autre tenant, identifiant
 * illisible → introuvable ; alerte close → état incompatible ; version dépassée → conflit nommant l'auteur.
 */
public interface TraitementAlertesContrat {

    TraitementAlertes traitement();

    /** La personne de la requête cesse de porter {@code decision.alertes.traiter}. */
    void priverDeLaPermission();

    RegleRepository regles();

    AlerteRepository alertes();

    <T> T enTransaction(Supplier<T> traitement);

    private Alerte ouverte(LocataireId locataire, PatientRef patient) {
        RegleDepistage regle = DecisionFabrique.approuvee(locataire, "R" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                dureeMax(7, AUJOURDHUI));
        regles().ajouter(regle);
        Alerte alerte = DecisionFabrique.alerte(locataire, patient, regle.id());
        alertes().ajouter(alerte);
        return alerte;
    }

    private void traiter(LocataireId locataire, String alerte, String patient, VersionAgregat version) {
        enTransaction(() -> {
            traitement().traiter(locataire, alerte, patient, new Modification(version, REDACTEUR, MAINTENANT));
            return null;
        });
    }

    @Test
    default void doitTraiterLAlerteOuverteDeLUsager() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Alerte alerte = ouverte(locataire, patient);

        // Act
        traiter(locataire, alerte.id().valeur().toString(), patient.valeur().toString(), VersionAgregat.INITIALE);

        // Assert
        Alerte traitee = alertes().parId(locataire, alerte.id()).orElseThrow();
        assertThat(traitee.suivi().etat()).isEqualTo(EtatAlerte.TRAITEE);
        assertThat(traitee.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(traitee.revision().auteur()).contains(REDACTEUR);
    }

    @Test
    default void doitRefuserSansLaPermissionDeTraiterEtLaisserLAlerteOuverte() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Alerte alerte = ouverte(locataire, patient);
        priverDeLaPermission();

        // Act
        Throwable refus = catchThrowable(() -> traiter(locataire, alerte.id().valeur().toString(), patient.valeur().toString(),
                VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOf(TraitementAlerteInterdit.class);
        assertThat(alertes().parId(locataire, alerte.id()).orElseThrow().suivi().etat()).isEqualTo(EtatAlerte.NOUVELLE);
    }

    /** Le refus précède toute lecture : sans la permission, l'existence d'une alerte n'est jamais révélée (403, pas 404). */
    @Test
    default void doitRefuserSansLaPermissionAvantDeChercherLAlerte() {
        // Arrange
        priverDeLaPermission();

        // Act & Assert
        assertThatThrownBy(() -> traiter(new LocataireId(UUID.randomUUID()), UUID.randomUUID().toString(),
                UUID.randomUUID().toString(), VersionAgregat.INITIALE)).isInstanceOf(TraitementAlerteInterdit.class);
    }

    @Test
    default void doitTenirPourIntrouvableLAlerteDUnAutreUsager() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Alerte alerte = ouverte(locataire, new PatientRef(UUID.randomUUID()));

        // Act & Assert
        assertThatThrownBy(() -> traiter(locataire, alerte.id().valeur().toString(), UUID.randomUUID().toString(),
                VersionAgregat.INITIALE)).isInstanceOf(AlerteIntrouvable.class);
    }

    @Test
    default void doitTenirPourIntrouvableLAlerteDUnAutreTenant() {
        // Arrange
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Alerte alerte = ouverte(new LocataireId(UUID.randomUUID()), patient);

        // Act & Assert
        assertThatThrownBy(() -> traiter(new LocataireId(UUID.randomUUID()), alerte.id().valeur().toString(),
                patient.valeur().toString(), VersionAgregat.INITIALE)).isInstanceOf(AlerteIntrouvable.class);
    }

    @Test
    default void doitTenirPourIntrouvableUnIdentifiantIllisible() {
        // Act & Assert
        assertThatThrownBy(() -> traiter(new LocataireId(UUID.randomUUID()), "pas-un-uuid", UUID.randomUUID().toString(),
                VersionAgregat.INITIALE)).isInstanceOf(AlerteIntrouvable.class);
    }

    @Test
    default void doitRefuserUneAlerteDejaClose() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Alerte alerte = ouverte(locataire, patient);
        traiter(locataire, alerte.id().valeur().toString(), patient.valeur().toString(), VersionAgregat.INITIALE);

        // Act & Assert
        assertThatThrownBy(() -> traiter(locataire, alerte.id().valeur().toString(), patient.valeur().toString(),
                new VersionAgregat(1))).isInstanceOf(EtatAlerteIncompatible.class);
    }

    @Test
    default void doitRefuserUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Alerte alerte = ouverte(locataire, patient);
        Alerte vue = alertes().parId(locataire, alerte.id()).orElseThrow();
        vue.marquerVue(DecisionFabrique.modification(vue, DecisionFabrique.APPROBATEUR));
        alertes().enregistrer(vue);

        // Act & Assert
        assertThatThrownBy(() -> traiter(locataire, alerte.id().valeur().toString(), patient.valeur().toString(),
                VersionAgregat.INITIALE)).isInstanceOf(ModificationConcurrente.class);
    }
}
