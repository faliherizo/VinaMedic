package ca.vinaitsolution.vinamedic.suivi.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.service.CompositionListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.OrigineMembre;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.entree;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.liste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Membres d'une liste (EF-09, CA-2) : portée ∪ ajoutés − retirés, une fois chacun, la portée d'abord. */
class CompositionListeTest {

    private final ListeTravail liste = liste(new LocataireId(UUID.randomUUID()), "Unité", PorteeListe.unite(UUID.randomUUID()));

    @Test
    void doitComposerLaPorteePuisLesAjoutsSansLesRetraits() {
        // Arrange
        UUID present = UUID.randomUUID();
        UUID annote = UUID.randomUUID();
        UUID retire = UUID.randomUUID();
        UUID ajoute = UUID.randomUUID();
        UUID ajouteRetire = UUID.randomUUID();
        EntreeListe annotation = entree(liste, annote, false, "Revoir");
        List<EntreeListe> entrees = List.of(annotation, entree(liste, retire, true, null), entree(liste, ajoute, false, null),
                entree(liste, ajouteRetire, true, null));

        // Act
        List<CompositionListe.Membre> membres = CompositionListe.composer(List.of(new UsagerRef(present), new UsagerRef(annote),
                new UsagerRef(retire), new UsagerRef(present)), entrees);

        // Assert
        assertThat(membres).extracting(membre -> membre.usager().valeur(), CompositionListe.Membre::origine).containsExactly(
                tuple(present, OrigineMembre.PORTEE), tuple(annote, OrigineMembre.PORTEE), tuple(ajoute, OrigineMembre.AJOUTE));
        assertThat(membres.get(0).entree()).isEmpty();
        assertThat(membres.get(1).entree()).contains(annotation);
    }

    @Test
    void doitNeComposerQueLesAjoutsDUneListeSansPortee() {
        // Arrange
        UUID ajoute = UUID.randomUUID();

        // Act
        List<CompositionListe.Membre> membres = CompositionListe.composer(List.of(), List.of(entree(liste, ajoute, false, null),
                entree(liste, ajoute, true, null)));

        // Assert
        assertThat(membres).singleElement().satisfies(membre -> {
            assertThat(membre.usager()).isEqualTo(new UsagerRef(ajoute));
            assertThat(membre.origine()).isEqualTo(OrigineMembre.AJOUTE);
            assertThat(membre.entree()).map(EntreeListe::estRetiree).contains(false);
        });
    }

    @Test
    void doitRendreUneListeVideSansPorteeNiEntree() {
        // Act
        List<CompositionListe.Membre> membres = CompositionListe.composer(List.of(), List.of());

        // Assert
        assertThat(membres).isEmpty();
        assertThat(Optional.of(membres)).isPresent();
    }
}
