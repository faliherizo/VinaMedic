package ca.vinaitsolution.vinamedic.suivi.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.suivi.application.commande.CreerListeTravailCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.RenommerListeTravailCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.CreerListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.RenommerListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireOptionsListesRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ListerListesTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireOptionsListesGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ListerListesTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.OptionsListesVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTravailIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListesTropNombreuses;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.doublure.AtelierListes;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejoursEnCoursMemoire;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.COLLEGUE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.liste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** Listes de travail (VM-09, CA-1, CA-8) : création, renommage, lecture, liste des listes et choix de création, dans la portée. */
class ListesTravailApplicationTest {

    private final AtelierListes atelier = new AtelierListes();
    private final UniteVue medecine = atelier.structure.unite("Hôpital de Sept-Îles", "Médecine 4e est");
    private final UniteVue clinique = atelier.structure.unite("CLSC de Baie-Comeau", "Clinique externe");
    private final CreerListeTravailGestionnaire creation = new CreerListeTravailGestionnaire(atelier.portee, atelier.horloge,
            UUID::randomUUID);

    @Test
    void doitCreerUneListeDUniteDansLaPorteeDeLUtilisateur() {
        // Arrange
        atelier.restreindreA(medecine.installationId());

        // Act
        ListeTravailVue liste = creation.traiter(new CreerListeTravailCommande(atelier.locataire, new NomListe("Médecine"),
                PorteeListe.unite(medecine.id()), PHARMACIENNE));

        // Assert
        assertThat(liste.nature()).isEqualTo("UNITE");
        assertThat(liste.uniteId()).contains(medecine.id());
        assertThat(liste.specialiteCode()).isEmpty();
        assertThat(liste.version()).isZero();
        assertThat(atelier.depots.nombre(atelier.locataire)).isEqualTo(1);
    }

    @Test
    void doitRefuserUneUniteHorsDeLaPorteeCommeUneUniteInconnue() {
        // Arrange
        atelier.restreindreA(medecine.installationId());
        CreerListeTravailCommande commande = new CreerListeTravailCommande(atelier.locataire, new NomListe("Clinique"),
                PorteeListe.unite(clinique.id()), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, refus ->
                assertThat(refus.erreurs()).containsExactly(new ErreurChamp("uniteId", CreerListeTravailGestionnaire.UNITE_INCONNUE)));
    }

    @Test
    void doitRefuserUneDeuxCentUniemeListe() {
        // Arrange
        IntStream.range(0, ListeTravail.MAXIMUM_PAR_TENANT).forEach(rang -> atelier.depots.ajouter(liste(atelier.locataire, "L" + rang,
                PorteeListe.personnelle())));
        CreerListeTravailCommande commande = new CreerListeTravailCommande(atelier.locataire, new NomListe("De trop"),
                PorteeListe.personnelle(), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(commande)).isInstanceOf(ListesTropNombreuses.class);
    }

    @Test
    void doitRenommerUneListeVisibleSurLaVersionLue() {
        // Arrange
        ListeTravail liste = liste(atelier.locataire, "Cardio", PorteeListe.specialite("CARD"));
        atelier.depots.ajouter(liste);
        RenommerListeTravailGestionnaire renommage = new RenommerListeTravailGestionnaire(atelier.portee, atelier.horloge);

        // Act
        VersionAgregat version = renommage.traiter(new RenommerListeTravailCommande(atelier.locataire, liste.id(),
                new NomListe("Cardiologie"), VersionAgregat.INITIALE, COLLEGUE));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        assertThat(atelier.depots.parId(atelier.locataire, liste.id()).orElseThrow().nom().valeur()).isEqualTo("Cardiologie");
    }

    @Test
    void doitTenirPourIntrouvableUneListeDUniteHorsDeLaPortee() {
        // Arrange
        ListeTravail liste = liste(atelier.locataire, "Clinique", PorteeListe.unite(clinique.id()));
        atelier.depots.ajouter(liste);
        atelier.restreindreA(medecine.installationId());
        LireListeTravailGestionnaire lecture = new LireListeTravailGestionnaire(atelier.portee);

        // Act & Assert
        assertThatThrownBy(() -> lecture.traiter(new LireListeTravailRequete(atelier.locataire, liste.id())))
                .isInstanceOf(ListeTravailIntrouvable.class);
    }

    @Test
    void doitTenirPourIntrouvableUneListeDontLUniteNExistePlus() {
        // Arrange
        ListeTravail liste = liste(atelier.locataire, "Disparue", PorteeListe.unite(UUID.randomUUID()));
        atelier.depots.ajouter(liste);
        LireListeTravailGestionnaire lecture = new LireListeTravailGestionnaire(atelier.portee);

        // Act & Assert
        assertThatThrownBy(() -> lecture.traiter(new LireListeTravailRequete(atelier.locataire, liste.id())))
                .isInstanceOf(ListeTravailIntrouvable.class);
    }

    @Test
    void doitLireUneListeVisible() {
        // Arrange
        ListeTravail liste = liste(atelier.locataire, "Médecine", PorteeListe.unite(medecine.id()));
        atelier.depots.ajouter(liste);
        LireListeTravailGestionnaire lecture = new LireListeTravailGestionnaire(atelier.portee);

        // Act
        ListeTravailVue lue = lecture.traiter(new LireListeTravailRequete(atelier.locataire, liste.id())).orElseThrow();

        // Assert
        assertThat(lue.nom()).isEqualTo("Médecine");
        assertThat(atelier.portee.unitesVisibles(atelier.locataire)).isEmpty();
    }

    @Test
    void doitTenirPourIntrouvableUneListeAbsente() {
        // Arrange
        LireListeTravailGestionnaire lecture = new LireListeTravailGestionnaire(atelier.portee);
        ListeTravailId absente = new ListeTravailId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> lecture.traiter(new LireListeTravailRequete(atelier.locataire, absente)))
                .isInstanceOf(ListeTravailIntrouvable.class);
    }

    @Test
    void doitListerLesListesVisiblesDansLaPorteeDeLUtilisateur() {
        // Arrange
        atelier.depots.ajouter(liste(atelier.locataire, "Clinique", PorteeListe.unite(clinique.id())));
        atelier.depots.ajouter(liste(atelier.locataire, "Médecine", PorteeListe.unite(medecine.id())));
        atelier.depots.ajouter(liste(atelier.locataire, "Personnelle", PorteeListe.personnelle()));
        atelier.restreindreA(medecine.installationId());
        ListerListesTravailGestionnaire liste = new ListerListesTravailGestionnaire(atelier.depots, atelier.portee);

        // Act
        Page<ListeTravailVue> page = liste.traiter(new ListerListesTravailRequete(atelier.locataire, new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).extracting(ListeTravailVue::nom).containsExactly("Médecine", "Personnelle");
    }

    @Test
    void doitProposerLesUnitesDeLaPorteeEtLesSpecialitesEnCours() {
        // Arrange
        atelier.restreindreA(medecine.installationId());
        atelier.admettre(medecine.id(), medecine.installationId(), "2026-11-15T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 80));
        LireOptionsListesGestionnaire options = new LireOptionsListesGestionnaire(atelier.portee,
                new SejoursEnCoursMemoire(atelier.sejours), atelier.modules);

        // Act
        OptionsListesVue proposees = options.traiter(new LireOptionsListesRequete(atelier.locataire));

        // Assert
        assertThat(proposees.unites()).extracting(OptionsListesVue.UniteVue::nom, OptionsListesVue.UniteVue::installationNom)
                .containsExactly(tuple("Médecine 4e est", "Hôpital de Sept-Îles"));
        assertThat(proposees.specialites()).extracting(UsagerListeVue.CodeVue::code).containsExactly("MED");
    }

    @Test
    void doitNeProposerAucuneSpecialiteQuandLeParcoursEstDesactive() {
        // Arrange
        atelier.admettre(medecine.id(), medecine.installationId(), "2026-11-15T09:00", AtelierListes.Clinique.de("MED", "PNEU", "F", 80));
        atelier.inactifs.add("parcours");
        LireOptionsListesGestionnaire options = new LireOptionsListesGestionnaire(atelier.portee,
                new SejoursEnCoursMemoire(atelier.sejours), atelier.modules);

        // Act
        OptionsListesVue proposees = options.traiter(new LireOptionsListesRequete(atelier.locataire));

        // Assert
        assertThat(proposees.specialites()).isEmpty();
        assertThat(proposees.unites()).hasSize(2);
        assertThat(List.copyOf(proposees.unites())).isEqualTo(proposees.unites());
    }
}
