package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.suivi.application.mappeur.ListesTravailMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.port.ListeTravailLecture;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.depot.ListeTravailDepot;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.ListeTravailJpa;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.mappeur.SuiviPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Listes visibles du tenant, paginées en base (par nom puis identifiant). Une portée d'installation restreint les listes d'unité aux
 * unités visibles ; un ensemble vide n'en laisse aucune (l'identifiant nul ne désigne aucune unité).
 */
@Repository
public class ListeTravailLectureAdaptateur implements ListeTravailLecture {

    private static final UUID AUCUNE_UNITE = new UUID(0, 0);
    private static final Pattern FORME_UUID = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final ListeTravailDepot depot;
    private final PorteeLocataire portee;

    public ListeTravailLectureAdaptateur(ListeTravailDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ListeTravailVue> lister(LocataireId locataire, Optional<Set<String>> unitesVisibles, Pagination pagination) {
        portee.appliquer(locataire);
        PageRequest demande = PageRequest.of(pagination.page() - 1, pagination.taille());
        org.springframework.data.domain.Page<ListeTravailJpa> lignes = unitesVisibles
                .map(unites -> depot.visibles(locataire.valeur(), identifiants(unites), demande))
                .orElseGet(() -> depot.findByLocataireIdOrderByNomAscIdAsc(locataire.valeur(), demande));
        return new Page<>(lignes.getContent().stream().map(ligne -> ListesTravailMappeur.liste(SuiviPersistanceMappeur.liste(ligne.ligne())))
                .toList(), pagination.page(), pagination.taille(), lignes.getTotalElements());
    }

    private static List<UUID> identifiants(Set<String> unites) {
        List<UUID> valides = unites.stream().filter(unite -> FORME_UUID.matcher(unite).matches()).map(UUID::fromString).toList();
        return valides.isEmpty() ? List.of(AUCUNE_UNITE) : valides;
    }
}
