package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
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

/** Doublure du port publié de referentiel : catalogues d'un tenant et correspondances (système, code) → valeur. */
public final class CataloguesFixes implements ValeursCatalogue {

    private final List<CatalogueVue> catalogues = new ArrayList<>();
    private final Map<String, UUID> correspondances = new HashMap<>();

    public UUID catalogue(String code) {
        UUID id = UUID.randomUUID();
        catalogues.add(new CatalogueVue(id, code, Map.of("fr-CA", code), 0));
        return id;
    }

    public void correspondance(UUID catalogue, String codeSource, UUID valeur) {
        correspondances.put(catalogue + "/SIL-P/" + codeSource, valeur);
    }

    @Override
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        return List.copyOf(catalogues);
    }

    @Override
    public Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId) {
        return catalogues.stream().filter(catalogue -> catalogue.id().toString().equals(catalogueId)).findFirst();
    }

    @Override
    public List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId) {
        return List.of();
    }

    @Override
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource,
                                                 String codeSource) {
        return Optional.ofNullable(correspondances.get(catalogueId + "/" + systemeSource + "/" + codeSource))
                .map(valeur -> new ValeurCatalogueVue(valeur, UUID.fromString(catalogueId), codeSource,
                        Map.of("fr-CA", codeSource), 0, LocalDate.parse("2026-01-01"), Optional.empty(), true, false));
    }
}
