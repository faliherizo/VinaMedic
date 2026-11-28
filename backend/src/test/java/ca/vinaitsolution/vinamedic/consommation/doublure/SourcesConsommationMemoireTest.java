package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Contrat des ports lus par la consommation contre la doublure. Les faits sources (annulation, remplacement, mouvements) sont
 * consignés puis traduits, à la lecture, en ce que la doublure reçoit : administrations en vigueur, présences reconstituées.
 */
class SourcesConsommationMemoireTest implements PortsPubliesVm07Contrat {

    private final LocataireId tenant = new LocataireId(UUID.randomUUID());
    private final Map<UUID, Consignee> administrations = new LinkedHashMap<>();
    private final List<Consigne<Sejour>> sejours = new ArrayList<>();
    private final List<Consigne<AntimicrobienDddVue>> antimicrobiens = new ArrayList<>();
    private final List<Consigne<Installation>> installations = new ArrayList<>();

    @Override
    public AdministrationsAntimicrobiens administrations() {
        return sources();
    }

    @Override
    public CatalogueDdd catalogue() {
        return sources();
    }

    @Override
    public PresencesUnites presences() {
        return sources();
    }

    @Override
    public RepertoireInstallations structure() {
        return sources();
    }

    @Override
    public LocataireId tenant() {
        return tenant;
    }

    @Override
    public UUID administrer(LocataireId locataire, Administration administration) {
        UUID id = UUID.randomUUID();
        administrations.put(id, new Consignee(locataire, administration));
        return id;
    }

    @Override
    public void annuler(LocataireId locataire, UUID administration) {
        administrations.remove(administration);
    }

    @Override
    public UUID remplacer(LocataireId locataire, UUID administration, BigDecimal quantite) {
        Consignee remplacee = administrations.remove(administration);
        return administrer(locataire, remplacee.administration().de(quantite));
    }

    @Override
    public void antimicrobien(LocataireId locataire, Antimicrobien antimicrobien) {
        antimicrobiens.add(new Consigne<>(locataire, new AntimicrobienDddVue(antimicrobien.code(), antimicrobien.abreviation(),
                Map.of("fr-CA", antimicrobien.libelle()), antimicrobien.codeAtc(), antimicrobien.codeAtc().substring(0, 5),
                antimicrobien.ddd())));
    }

    @Override
    public void sejour(LocataireId locataire, Sejour sejour) {
        sejours.add(new Consigne<>(locataire, sejour));
    }

    @Override
    public void installation(LocataireId locataire, Installation installation) {
        installations.add(new Consigne<>(locataire, installation));
    }

    /** La doublure telle que la reçoit un essai d'application : faits sources traduits. */
    private SourcesConsommationMemoire sources() {
        SourcesConsommationMemoire sources = new SourcesConsommationMemoire();
        administrations.values().forEach(consignee -> sources.administrer(consignee.locataire(), consignee.administration().vue()));
        antimicrobiens.forEach(consigne -> sources.antimicrobien(consigne.locataire(), consigne.element()));
        installations.forEach(consigne -> sources.installation(consigne.locataire(), new InstallationVue(consigne.element().id(),
                consigne.element().code(), consigne.element().nom(), LocalDate.of(2020, 1, 1), Optional.empty(), true,
                Optional.empty()), consigne.element().unites()));
        sejours.forEach(consigne -> presences(consigne.element())
                .forEach(presence -> sources.presence(consigne.locataire(), presence)));
        return sources;
    }

    /** Chaque mouvement effectif court jusqu'au suivant ; la sortie n'est pas une présence. */
    private static List<PresenceUniteVue> presences(Sejour sejour) {
        List<Mouvement> effectifs = sejour.mouvements().stream().filter(mouvement -> !mouvement.annule()).toList();
        List<PresenceUniteVue> presences = new ArrayList<>();
        for (int rang = 0; rang < effectifs.size(); rang++) {
            Mouvement mouvement = effectifs.get(rang);
            Optional<Mouvement> suivant = rang + 1 < effectifs.size() ? Optional.of(effectifs.get(rang + 1)) : Optional.empty();
            if (!"SORTIE".equals(mouvement.nature())) {
                presences.add(new PresenceUniteVue(sejour.id(), sejour.patient(), sejour.installation(), mouvement.unite(),
                        mouvement.debut(), suivant.map(Mouvement::debut).orElse(LocalDateTime.MAX)));
            }
        }
        return presences;
    }

    private record Consignee(LocataireId locataire, Administration administration) {
    }

    private record Consigne<T>(LocataireId locataire, T element) {
    }
}
