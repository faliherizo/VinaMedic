package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.LieuUsagerVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Lieu des usagers d'une page d'interventions (VM-27, EF-17, ADR 0065) : séjour en cours (dernier séjour, sans sortie effective) et unité de
 * son dernier mouvement effectif, lus <strong>en lot</strong> par le port publié des séjours ; installations et unités nommées par le
 * répertoire publié d'{@code organisation}, qui ne lit que les installations et les unités de ces séjours (une lecture chacune) ;
 * une installation inconnue du répertoire ne donne aucun lieu. Un séjour hors de la portée d'installation de l'utilisateur
 * ({@link UnitesAutorisees},
 * règle 8) ne donne aucun lieu, comme un usager sorti ou sans séjour : l'absence ne dit pas où séjourne l'usager. Module
 * {@code parcours} désactivé : aucun lieu.
 */
public class LieuxDesUsagers {

    private final SejoursEnCours sejours;
    private final ModulesInactifs modules;
    private final UnitesAutorisees autorisees;

    public LieuxDesUsagers(SejoursEnCours sejours, ModulesInactifs modules, UnitesAutorisees autorisees) {
        this.sejours = sejours;
        this.modules = modules;
        this.autorisees = autorisees;
    }

    /** Lieu de chacun de ces usagers (ceux d'une page, au plus {@value SejoursEnCours#LIMITE_MAXIMALE}) ; un usager sans lieu est omis. */
    public Map<UUID, LieuUsagerVue> de(LocataireId locataire, Set<UUID> usagers) {
        if (usagers.isEmpty() || modules.modulesInactifs(locataire).contains(UsagersDesUnites.PARCOURS)) {
            return Map.of();
        }
        List<SejourEnCoursVue> enCours = sejours.derniersDe(locataire, usagers.stream().map(UUID::toString).collect(Collectors.toSet()))
                .stream().filter(sejour -> sejour.periode().sortiLe().isEmpty())
                .filter(sejour -> autorisees.portee().autorise(autorisees.permission(), sejour.installationId().toString())).toList();
        if (enCours.isEmpty()) {
            return Map.of();
        }
        Map<UUID, String> codes = autorisees.structure().installations(locataire,
                        enCours.stream().map(SejourEnCoursVue::installationId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(InstallationVue::id, InstallationVue::code));
        Map<UUID, String> noms = autorisees.structure().unites(locataire,
                        enCours.stream().flatMap(sejour -> sejour.localisation().uniteId().stream()).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(UniteVue::id, UniteVue::nom));
        return enCours.stream().filter(sejour -> codes.containsKey(sejour.installationId()))
                .collect(Collectors.toUnmodifiableMap(SejourEnCoursVue::patientId, sejour -> lieu(sejour, codes, noms)));
    }

    /** Installation inconnue du répertoire : le séjour est écarté avant (aucun lieu plutôt qu'un code vide). */
    private static LieuUsagerVue lieu(SejourEnCoursVue sejour, Map<UUID, String> codes, Map<UUID, String> noms) {
        Optional<LieuUsagerVue.Unite> unite = sejour.localisation().uniteId()
                .flatMap(id -> Optional.ofNullable(noms.get(id)).map(nom -> new LieuUsagerVue.Unite(id, nom)));
        return new LieuUsagerVue(sejour.installationId(), codes.get(sejour.installationId()), unite);
    }
}
