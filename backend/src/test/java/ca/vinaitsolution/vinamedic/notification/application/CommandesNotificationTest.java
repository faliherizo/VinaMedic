package ca.vinaitsolution.vinamedic.notification.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.notification.application.commande.DefinirDestinatairesCommande;
import ca.vinaitsolution.vinamedic.notification.application.commande.ExpedierNotificationsCommande;
import ca.vinaitsolution.vinamedic.notification.application.commande.PreparerNotificationsCommande;
import ca.vinaitsolution.vinamedic.notification.application.commande.gestionnaire.DefinirDestinatairesGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.commande.gestionnaire.ExpedierNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinamedic.notification.application.port.RedactionNotification;
import ca.vinaitsolution.vinamedic.notification.application.requete.LireDestinatairesRequete;
import ca.vinaitsolution.vinamedic.notification.application.requete.ListerNotificationsRequete;
import ca.vinaitsolution.vinamedic.notification.application.requete.gestionnaire.LireDestinatairesGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.requete.gestionnaire.ListerNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinamedic.notification.application.vue.DestinatairesVue;
import ca.vinaitsolution.vinamedic.notification.application.vue.NotificationVue;
import ca.vinaitsolution.vinamedic.notification.doublure.DestinatairesMemoire;
import ca.vinaitsolution.vinamedic.notification.doublure.NotificationFabrique;
import ca.vinaitsolution.vinamedic.notification.doublure.NotificationMemoire;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Destinataires, préparation (CA-1, CA-3), expédition et reprises (CA-4) des notifications, sur doublures. */
class CommandesNotificationTest {

    private static final Acteur ACTEUR = new Acteur("admin-1");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DestinatairesMemoire destinataires = new DestinatairesMemoire();
    private final NotificationMemoire notifications = new NotificationMemoire();
    private final List<CourrielVue> envoyes = new ArrayList<>();
    private final RedactionNotification redaction = (type, chemin, destinataire) -> new CourrielVue(destinataire, "Sujet " + type,
            "https://vinamedic.exemple.test" + chemin);

    @Test
    void doitPreparerUneNotificationParAdresseDesigneePourLeType() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of(" vinamedic@exemple.ca ", "garde@exemple.ca"), "MESSAGE_EN_EXCEPTION", List.of("hl7@exemple.ca")));

        // Act
        int preparees = preparation().traiter(new PreparerNotificationsCommande(locataire, "ALERTE_PORTEUR"));

        // Assert
        assertThat(preparees).isEqualTo(2);
        assertThat(lister()).extracting(NotificationVue::destinataire).containsExactlyInAnyOrder("vinamedic@exemple.ca", "garde@exemple.ca");
        assertThat(lister()).allSatisfy(vue -> assertThat(vue.statut()).isEqualTo("EN_ATTENTE"));
    }

    @Test
    void doitNePreparerAucuneNotificationSansDestinataire() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of()));

        // Act
        int preparees = preparation().traiter(new PreparerNotificationsCommande(locataire, "MESSAGE_EN_EXCEPTION"));

        // Assert
        assertThat(preparees).isZero();
        assertThat(new LireDestinatairesGestionnaire(destinataires).traiter(new LireDestinatairesRequete(locataire)))
                .contains(new DestinatairesVue(Map.of(), List.of("ALERTE_PORTEUR", "MESSAGE_EN_EXCEPTION", "EVENEMENT_SECURITE",
                        "COMPLICATION")));
    }

    @Test
    void doitRendreLesAdressesTrieesParType() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of("z@exemple.ca", "a@exemple.ca")));

        // Act
        Optional<DestinatairesVue> vue = new LireDestinatairesGestionnaire(destinataires).traiter(new LireDestinatairesRequete(locataire));

        // Assert
        assertThat(vue).get().extracting(DestinatairesVue::parType).isEqualTo(Map.of("ALERTE_PORTEUR", List.of("a@exemple.ca", "z@exemple.ca")));
    }

    @Test
    void doitRefuserParChampUnTypeInconnuEtUneAdresseInvalide() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Map.of("INCONNU", List.of("a@exemple.ca"),
                        "ALERTE_PORTEUR", List.of("pas-une-adresse"))))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("destinataires.ALERTE_PORTEUR",
                        "notification.adresse-invalide"), new ErreurChamp("destinataires.INCONNU", "notification.type-inconnu")));
    }

    @Test
    void doitRefuserPlusDeVingtAdressesDistinctes() {
        // Arrange
        List<String> adresses = IntStream.rangeClosed(1, 21).mapToObj(i -> "a" + i + "@exemple.ca").toList();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Map.of("MESSAGE_EN_EXCEPTION", adresses)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("destinataires.MESSAGE_EN_EXCEPTION",
                        "notification.destinataires-trop-nombreux")));
    }

    @Test
    void doitExpedierLesNotificationsEnAttenteAvecUnLienVersLaVue() {
        // Arrange
        definir(Map.of("MESSAGE_EN_EXCEPTION", List.of("hl7@exemple.ca")));
        preparation().traiter(new PreparerNotificationsCommande(locataire, "MESSAGE_EN_EXCEPTION"));

        // Act
        int traitees = expedition(ExpediteurCourriel.Resultat.ENVOYE).traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(traitees).isEqualTo(1);
        assertThat(envoyes).containsExactly(new CourrielVue("hl7@exemple.ca", "Sujet MESSAGE_EN_EXCEPTION",
                "https://vinamedic.exemple.test/administration/integration"));
        assertThat(lister()).singleElement().satisfies(vue -> assertThat(vue.statut()).isEqualTo("ENVOYEE"));
    }

    @Test
    void doitRetenterUnEchecPassagerPuisMarquerEnEchecALaTroisieme() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of("vinamedic@exemple.ca")));
        preparation().traiter(new PreparerNotificationsCommande(locataire, "ALERTE_PORTEUR"));
        ExpedierNotificationsGestionnaire enPanne = expedition(ExpediteurCourriel.Resultat.ECHEC_PASSAGER);
        enPanne.traiter(new ExpedierNotificationsCommande(locataire));
        enPanne.traiter(new ExpedierNotificationsCommande(locataire));

        // Act
        enPanne.traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.statut()).isEqualTo("ECHEC");
            assertThat(vue.tentatives()).isEqualTo(3);
            assertThat(vue.motif()).contains("echec-passager");
        });
        assertThat(enPanne.traiter(new ExpedierNotificationsCommande(locataire))).isZero();
    }

    @Test
    void doitMarquerEnEchecSansRepriseQuandLeCanalNEstPasConfigure() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of("vinamedic@exemple.ca")));
        preparation().traiter(new PreparerNotificationsCommande(locataire, "ALERTE_PORTEUR"));

        // Act
        expedition(ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE).traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.statut()).isEqualTo("ECHEC");
            assertThat(vue.tentatives()).isEqualTo(1);
            assertThat(vue.motif()).contains("canal-non-configure");
        });
    }

    private void definir(Map<String, List<String>> parType) {
        new DefinirDestinatairesGestionnaire(destinataires).traiter(new DefinirDestinatairesCommande(locataire, parType, ACTEUR));
    }

    private PreparerNotificationsGestionnaire preparation() {
        return new PreparerNotificationsGestionnaire(destinataires, notifications, UUID::randomUUID, NotificationFabrique.horloge());
    }

    private ExpedierNotificationsGestionnaire expedition(ExpediteurCourriel.Resultat resultat) {
        return new ExpedierNotificationsGestionnaire(notifications, redaction, courriel -> {
            envoyes.add(courriel);
            return resultat;
        }, NotificationFabrique.horloge());
    }

    private List<NotificationVue> lister() {
        return new ListerNotificationsGestionnaire(notifications).traiter(new ListerNotificationsRequete(locataire, new Pagination(1, 20)))
                .elements();
    }
}
