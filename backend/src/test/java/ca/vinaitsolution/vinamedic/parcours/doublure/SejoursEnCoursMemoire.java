package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.UsagersEnSejourVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Doublure du port publié des séjours en cours (VM-09), lue sur les séjours de la doublure du dépôt ; aucune traduction. */
public class SejoursEnCoursMemoire implements SejoursEnCours {

    private final SejourRepositoryMemoire sejours;

    public SejoursEnCoursMemoire(SejourRepositoryMemoire sejours) {
        this.sejours = sejours;
    }

    @Override
    public LotSejoursEnCoursVue dansLUnite(LocataireId locataire, String uniteId, int limite) {
        verifier(limite);
        return lot(locataire, sejour -> sejour.localisation().map(UniteRef::valeur).map(Object::toString)
                .filter(unite -> unite.equals(uniteId)).isPresent(), limite);
    }

    @Override
    public UsagersEnSejourVue usagersDansLesUnites(LocataireId locataire, Set<String> unites, int limite) {
        verifier(limite);
        List<UUID> patients = lot(locataire, sejour -> sejour.localisation().map(UniteRef::valeur).map(Object::toString)
                .filter(unites::contains).isPresent(), LIMITE_MAXIMALE).sejours().stream().map(SejourEnCoursVue::patientId).distinct()
                .sorted().toList();
        return new UsagersEnSejourVue(Set.copyOf(patients.subList(0, Math.min(limite, patients.size()))), patients.size() > limite);
    }

    @Override
    public LotSejoursEnCoursVue deLaSpecialite(LocataireId locataire, String specialiteCode, int limite) {
        verifier(limite);
        return lot(locataire, sejour -> sejour.clinique().specialite().map(CodeSource::code).filter(code -> code.equals(specialiteCode))
                .isPresent(), limite);
    }

    @Override
    public List<SejourEnCoursVue> derniersDe(LocataireId locataire, Set<String> patients) {
        if (patients.size() > LIMITE_MAXIMALE) {
            throw new IllegalArgumentException("trop d'usagers");
        }
        Map<String, Sejour> derniers = sejours.actifs().stream().filter(sejour -> sejour.locataire().equals(locataire))
                .filter(sejour -> patients.contains(sejour.contexte().patient().valeur().toString()))
                .collect(Collectors.toMap(sejour -> sejour.contexte().patient().valeur().toString(), sejour -> sejour,
                        (premier, second) -> admission(premier).isAfter(admission(second)) ? premier : second));
        return derniers.values().stream().sorted(Comparator.comparing(SejoursEnCoursMemoire::admission))
                .map(SejoursEnCoursMemoire::vue).toList();
    }

    @Override
    public List<CliniqueVue.CodeVue> specialitesEnCours(LocataireId locataire) {
        return sejours.actifs().stream().filter(sejour -> sejour.locataire().equals(locataire) && sejour.sortie().isEmpty())
                .map(sejour -> sejour.clinique().specialite()).flatMap(Optional::stream).distinct()
                .sorted(Comparator.comparing(CodeSource::code).thenComparing(CodeSource::systeme))
                .map(code -> new CliniqueVue.CodeVue(code.systeme(), code.code(), Map.of())).toList();
    }

    private LotSejoursEnCoursVue lot(LocataireId locataire, Predicate<Sejour> filtre, int limite) {
        List<SejourEnCoursVue> trouves = sejours.actifs().stream()
                .filter(sejour -> sejour.locataire().equals(locataire) && sejour.sortie().isEmpty()).filter(filtre)
                .sorted(Comparator.comparing(SejoursEnCoursMemoire::admission).thenComparing(sejour -> sejour.id().valeur()))
                .map(SejoursEnCoursMemoire::vue).toList();
        return trouves.size() > limite ? new LotSejoursEnCoursVue(trouves.subList(0, limite), true)
                : new LotSejoursEnCoursVue(trouves, false);
    }

    private static SejourEnCoursVue vue(Sejour sejour) {
        Optional<Mouvement> courant = sejour.historique().mouvements().reversed().stream().filter(Mouvement::estEffectif).findFirst()
                .filter(mouvement -> mouvement.nature() != NatureMouvement.SORTIE);
        ContexteClinique clinique = sejour.clinique();
        return new SejourEnCoursVue(sejour.id().valeur(), sejour.contexte().patient().valeur(), sejour.contexte().installation().valeur(),
                new SejourEnCoursVue.Localisation(courant.map(mouvement -> mouvement.unite().valeur()), courant.map(Mouvement::debut)),
                new SejourEnCoursVue.Periode(admission(sejour), sejour.sortie()),
                new SejourEnCoursVue.Clinique(clinique.medecinTraitant().map(medecin -> new CliniqueVue.MedecinVue(medecin.code().code(),
                        medecin.nom())), clinique.specialite().map(SejoursEnCoursMemoire::code),
                        clinique.raisonAdmission().map(SejoursEnCoursMemoire::code),
                        new SejourListeVue.ProfilVue(sejour.profil().sexe().map(CodeSource::code), sejour.profil().age())));
    }

    private static CliniqueVue.CodeVue code(CodeSource code) {
        return new CliniqueVue.CodeVue(code.systeme(), code.code(), Map.of());
    }

    private static LocalDateTime admission(Sejour sejour) {
        return sejour.historique().mouvements().getFirst().debut();
    }

    private static void verifier(int limite) {
        if (limite < 1 || limite > LIMITE_MAXIMALE) {
            throw new IllegalArgumentException("limite hors bornes");
        }
    }
}
