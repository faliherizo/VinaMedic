package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTravailIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Portée de l'utilisateur sur les listes (MT-07, CA-8) : une liste d'unité n'est visible que si l'installation de son unité est
 * autorisée pour {@value #GERER} ; un membre d'une installation non autorisée n'est pas rendu. Hors portée = introuvable (404).
 */
public record PorteeListes(ListeTravailRepository listes, RepertoireInstallations structure, PorteeUtilisateur utilisateur) {

    /** Permission de gestion des listes ; aussi celle qu'un destinataire du suivi doit détenir. */
    public static final String GERER = "suivi.listes-travail.gerer";
    /** Permission de prise en charge et de transfert du suivi d'un usager. */
    public static final String TRANSFERER = "suivi.suivis.transferer";
    /** Permission de consultation de la ligne du temps d'un usager (VM-08). */
    public static final String LIRE_LIGNE_TEMPS = "suivi.ligne-temps.lire";

    public PorteeListes {
        Objects.requireNonNull(listes, "listes");
        Objects.requireNonNull(structure, "structure");
        Objects.requireNonNull(utilisateur, "utilisateur");
    }

    /** @throws ListeTravailIntrouvable si la liste est absente du tenant ou hors de la portée de l'utilisateur */
    public ListeTravail visible(LocataireId locataire, ListeTravailId id) {
        ListeTravail liste = listes.parId(locataire, id).orElseThrow(ListeTravailIntrouvable::new);
        if (!estVisible(liste, unites(locataire))) {
            throw new ListeTravailIntrouvable();
        }
        return liste;
    }

    /** Unités du tenant dans la portée de l'utilisateur. */
    public List<UniteVue> unitesAutorisees(LocataireId locataire) {
        return unites(locataire).stream().filter(unite -> autorise(unite.installationId())).toList();
    }

    /** Unités visibles (UUID textuels) ; vide : toutes (la permission vaut pour tout le tenant). */
    public Optional<Set<String>> unitesVisibles(LocataireId locataire) {
        if (utilisateur.installationsAutorisees(GERER).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(unitesAutorisees(locataire).stream().map(unite -> unite.id().toString()).collect(Collectors.toSet()));
    }

    /** Unité du tenant de cet identifiant, si elle est dans la portée de l'utilisateur. */
    public Optional<UniteVue> uniteAutorisee(LocataireId locataire, UUID unite) {
        return unitesAutorisees(locataire).stream().filter(candidate -> candidate.id().equals(unite)).findFirst();
    }

    /** La permission de gérer les listes est-elle restreinte à certaines installations ? */
    public boolean estRestreinte() {
        return utilisateur.installationsAutorisees(GERER).isPresent();
    }

    public boolean autorise(UUID installation) {
        return utilisateur.autorise(GERER, installation.toString());
    }

    private boolean estVisible(ListeTravail liste, List<UniteVue> unites) {
        return liste.portee().unite().map(unite -> unites.stream().filter(candidate -> candidate.id().equals(unite))
                .findFirst().map(trouvee -> autorise(trouvee.installationId())).orElse(false)).orElse(true);
    }

    private List<UniteVue> unites(LocataireId locataire) {
        return structure.unites(locataire);
    }
}
