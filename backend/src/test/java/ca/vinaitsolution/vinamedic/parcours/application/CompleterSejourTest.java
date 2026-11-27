package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.commande.CompleterSejourCommande;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.CompleterSejourGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CompletionVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.doublure.ParcoursFabrique;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejourRepositoryMemoire;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Complétion du contexte clinique d'un séjour par la réception ADT (ST-16 a, règles 1 et 2). */
class CompleterSejourTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final InstallationRef hull = new InstallationRef(UUID.randomUUID());
    private final SejourRepositoryMemoire sejours = new SejourRepositoryMemoire();
    private final CompleterSejourGestionnaire completion = new CompleterSejourGestionnaire(sejours);

    @Test
    void doitCompleterLeSejourAvecLesCodesDuSystemeSource() {
        // Arrange
        Sejour sejour = ParcoursFabrique.sejour(locataire, hull, "V-1");
        sejours.ajouter(sejour);

        // Act
        boolean complete = completion.traiter(commande("V-1"));

        // Assert
        assertThat(complete).isTrue();
        assertThat(sejours.parNumero(locataire, hull, sejour.contexte().numero())).get().extracting(Sejour::clinique)
                .isEqualTo(new ContexteClinique(Optional.of(new ContexteClinique.Medecin(new CodeSource("CLINIBASE", "M1"), "Dupont")),
                        Optional.of(new CodeSource("CLINIBASE", "MED")), Optional.empty(),
                        Optional.of(new ContexteClinique.Diagnostic("A41.9", "Sepsis", "I10C"))));
    }

    @Test
    void doitIgnorerUnSejourInconnu() {
        // Act
        boolean complete = completion.traiter(commande("V-INCONNU"));

        // Assert
        assertThat(complete).isFalse();
    }

    private CompleterSejourCommande commande(String visite) {
        return new CompleterSejourCommande(locataire, new CompletionVue(hull.valeur().toString(), visite, "CLINIBASE",
                new CompletionVue.Clinique(Optional.of(new CompletionVue.Medecin("M1", "Dupont")), Optional.of("MED"), Optional.empty(),
                        Optional.of(new CompletionVue.Diagnostic("A41.9", "Sepsis", "I10C")))));
    }
}
