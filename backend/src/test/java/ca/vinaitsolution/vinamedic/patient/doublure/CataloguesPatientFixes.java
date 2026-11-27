package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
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

/** Référentiel fixe du module patient (ST-13 bis) : catalogues, valeurs, correspondances par système source, désignations par rôle. */
public final class CataloguesPatientFixes implements ValeursCatalogue, DesignationsCatalogues {

    private final List<CatalogueVue> catalogues = new ArrayList<>();
    private final List<ValeurCatalogueVue> valeurs = new ArrayList<>();
    private final Map<String, UUID> correspondances = new HashMap<>();
    private final Map<String, UUID> designations = new HashMap<>();

    public void designer(String role, UUID catalogue) {
        designations.put(role, catalogue);
    }

    @Override
    public Optional<UUID> designe(LocataireId locataire, String role) {
        return Optional.ofNullable(designations.get(role));
    }

    public UUID catalogue(String code) {
        UUID id = UUID.randomUUID();
        catalogues.add(new CatalogueVue(id, code, Map.of("fr-CA", code), 0));
        return id;
    }

    public UUID valeur(UUID catalogue, String code, boolean estEnVigueur) {
        UUID id = UUID.randomUUID();
        valeurs.add(new ValeurCatalogueVue(id, catalogue, code, Map.of("fr-CA", code), valeurs.size(), LocalDate.parse("2020-01-01"),
                Optional.empty(), estEnVigueur, false));
        return id;
    }

    public void correspondance(UUID catalogue, String systemeSource, String codeSource, UUID valeur) {
        correspondances.put(catalogue + "/" + systemeSource + "/" + codeSource, valeur);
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
        return valeurs.stream().filter(valeur -> valeur.catalogueId().toString().equals(catalogueId)).toList();
    }

    @Override
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource, String codeSource) {
        UUID cible = correspondances.get(catalogueId + "/" + systemeSource + "/" + codeSource);
        return valeurs.stream().filter(valeur -> valeur.id().equals(cible)).findFirst();
    }
}
