package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Doublure des catalogues lus par la ligne du temps : spécimens et organismes désignés par le laboratoire, analyses suivies
 * désignées pour {@value ResultatsPatient#ROLE_ANALYSES_SUIVIES}, valeurs nommées en français et en anglais.
 */
public final class CataloguesSuivi implements CataloguesLaboratoire, DesignationsCatalogues, ValeursCatalogue {

    public static final UUID SPECIMENS = UUID.fromString("5e080000-0000-4000-8000-00000000aa01");
    public static final UUID ORGANISMES = UUID.fromString("5e080000-0000-4000-8000-00000000aa02");
    public static final UUID ANALYSES = UUID.fromString("5e080000-0000-4000-8000-00000000aa03");

    private final Map<UUID, List<ValeurCatalogueVue>> valeurs = new HashMap<>();
    private boolean estDesigne = true;

    /** Ajoute une valeur nommée au catalogue ; rend son identifiant. */
    public UUID valeur(UUID catalogue, String code, String francais, int ordre) {
        UUID id = UUID.randomUUID();
        valeurs.computeIfAbsent(catalogue, cle -> new ArrayList<>()).add(new ValeurCatalogueVue(id, catalogue, code,
                Map.of("fr-CA", francais, "en-CA", francais + " (en)"), ordre, LocalDate.parse("2020-01-01"), Optional.empty(),
                true, false));
        return id;
    }

    /** Le tenant n'a désigné aucun catalogue. */
    public void aucuneDesignation() {
        estDesigne = false;
    }

    @Override
    public Optional<String> catalogueOrganismes(LocataireId locataire) {
        return designe(ORGANISMES);
    }

    @Override
    public Optional<String> catalogueSpecimens(LocataireId locataire) {
        return designe(SPECIMENS);
    }

    @Override
    public List<String> codesObservationOrganisme(LocataireId locataire) {
        return List.of();
    }

    @Override
    public Optional<UUID> designe(LocataireId locataire, String role) {
        return Optional.of(ANALYSES).filter(catalogue -> estDesigne && ResultatsPatient.ROLE_ANALYSES_SUIVIES.equals(role));
    }

    @Override
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        return List.of();
    }

    @Override
    public Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId) {
        return Optional.empty();
    }

    @Override
    public List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId) {
        return List.copyOf(valeurs.getOrDefault(UUID.fromString(catalogueId), List.of()));
    }

    @Override
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource, String codeSource) {
        return Optional.empty();
    }

    private Optional<String> designe(UUID catalogue) {
        return Optional.of(catalogue.toString()).filter(id -> estDesigne);
    }
}
