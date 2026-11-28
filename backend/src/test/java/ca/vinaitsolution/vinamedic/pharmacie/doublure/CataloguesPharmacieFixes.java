package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Doublure du port publié du référentiel : un catalogue de voies (IV, PO en vigueur ; SC suspendue) et un catalogue d'unités
 * (G, MG), identiques pour tout tenant ; correspondances des codes source déclarées par le test (VM-04).
 */
public final class CataloguesPharmacieFixes implements ValeursCatalogue {

    public static final UUID VOIES = UUID.fromString("0f3c2b1a-0000-4000-8000-00000000c001");
    public static final UUID UNITES = UUID.fromString("0f3c2b1a-0000-4000-8000-00000000c002");
    /** Catalogue des médicaments (rôle {@code pharmacie.medicament}) : seulement résolu par les correspondances (VM-04). */
    public static final UUID MEDICAMENTS = UUID.fromString("0f3c2b1a-0000-4000-8000-00000000c003");

    private final Map<String, ValeurCatalogueVue> correspondances = new HashMap<>();

    /** Correspondance en vigueur : ce code du système source désigne la valeur {@code codeCible} de ce catalogue. */
    public CataloguesPharmacieFixes correspondre(UUID catalogue, String systeme, String code, String codeCible) {
        correspondances.put(catalogue + "|" + systeme + "|" + code, valeur(catalogue, codeCible, true));
        return this;
    }

    @Override
    public List<CatalogueVue> catalogues(LocataireId locataire) {
        return List.of(new CatalogueVue(VOIES, "voie-administration", Map.of("fr-CA", "Voies"), 0),
                new CatalogueVue(UNITES, "unite-dose", Map.of("fr-CA", "Unités"), 0));
    }

    @Override
    public Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId) {
        return catalogues(locataire).stream().filter(catalogue -> catalogue.id().toString().equals(catalogueId)).findFirst();
    }

    @Override
    public List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId) {
        if (VOIES.toString().equals(catalogueId)) {
            return List.of(valeur(VOIES, "IV", true), valeur(VOIES, "PO", true), valeur(VOIES, "SC", false));
        }
        return UNITES.toString().equals(catalogueId) ? List.of(valeur(UNITES, "G", true), valeur(UNITES, "MG", true)) : List.of();
    }

    @Override
    public Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource,
                                                 String codeSource) {
        return Optional.ofNullable(correspondances.get(catalogueId + "|" + systemeSource + "|" + codeSource));
    }

    private static ValeurCatalogueVue valeur(UUID catalogue, String code, boolean estEnVigueur) {
        return new ValeurCatalogueVue(UUID.nameUUIDFromBytes(code.getBytes()), catalogue, code, Map.of("fr-CA", code.toLowerCase()),
                1, LocalDate.parse("2020-01-01"), Optional.empty(), estEnVigueur, !estEnVigueur);
    }
}
