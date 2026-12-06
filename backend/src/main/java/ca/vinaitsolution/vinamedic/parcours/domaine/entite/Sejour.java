package ca.vinaitsolution.vinamedic.parcours.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.AnnulationImpossible;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.ChronologieInvalide;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourAnnule;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourClos;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Séjour d'un patient dans une installation (ST-01, ST-04). Invariants : il commence par une admission ; la chronologie ne
 * recule jamais ; clos par la sortie, il ne reçoit plus rien. La sortie et la localisation courante sont **calculées** sur les
 * mouvements effectifs ; une annulation (A12, A13) marque le mouvement visé sans l'effacer (ST-04, règles 1 et 5). VM-20 : l'annulation
 * de l'admission (A11) annule le séjour entier, sans rien effacer ; un séjour annulé ne reçoit plus rien.
 */
public final class Sejour {

    private final SejourId id;
    private final LocataireId locataire;
    private final ContexteSejour contexte;
    private final List<Mouvement> mouvements;
    private ContexteClinique clinique = ContexteClinique.VIDE;
    private ProfilAdmission profil = ProfilAdmission.INCONNU;

    /**
     * Historique d'un séjour existant : tous ses mouvements dans l'ordre, annulés compris. Il commence par une admission ; une
     * admission annulée (A11) n'est suivie d'aucun mouvement effectif.
     */
    public record Historique(List<Mouvement> mouvements) {

        public Historique {
            mouvements = List.copyOf(mouvements);
            if (mouvements.isEmpty() || mouvements.getFirst().nature() != NatureMouvement.ADMISSION) {
                throw new IllegalArgumentException("Un séjour commence par une admission");
            }
            if (!mouvements.getFirst().estEffectif() && mouvements.stream().anyMatch(Mouvement::estEffectif)) {
                throw new IllegalArgumentException("Un séjour annulé n'a aucun mouvement effectif");
            }
        }
    }

    public Sejour(SejourId id, LocataireId locataire, ContexteSejour contexte, Historique historique) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.contexte = Objects.requireNonNull(contexte, "contexte");
        this.mouvements = new ArrayList<>(historique.mouvements());
    }

    public static Sejour admettre(SejourId id, LocataireId locataire, ContexteSejour contexte, Mouvement admission) {
        return new Sejour(id, locataire, contexte, new Historique(
                List.of(new Mouvement(admission.unite(), admission.debut(), NatureMouvement.ADMISSION))));
    }

    /** ST-16 a, règle 1 : fusion champ par champ ; un séjour clos accepte encore les corrections administratives (A08). */
    public void completerContexte(ContexteClinique recu) {
        clinique = clinique.completer(Objects.requireNonNull(recu, "recu"));
    }

    public ContexteClinique clinique() {
        return clinique;
    }

    /** ST-20, ADR 0032 : profil fixé à l'admission (photographie), jamais modifié par une correction ultérieure. */
    public void fixerProfil(ProfilAdmission admission) {
        profil = Objects.requireNonNull(admission, "admission");
    }

    public ProfilAdmission profil() {
        return profil;
    }

    public void transferer(UniteRef unite, LocalDateTime debut) {
        exigerOuvertEtPosterieur(debut);
        mouvements.add(new Mouvement(unite, debut, NatureMouvement.TRANSFERT));
    }

    public void sortir(LocalDateTime moment) {
        exigerOuvertEtPosterieur(moment);
        mouvements.add(new Mouvement(dernierEffectif().orElseThrow().unite(), moment, NatureMouvement.SORTIE));
    }

    /**
     * Annule le dernier mouvement effectif s'il est de cette nature (A12 : transfert ; A13 : sortie, le séjour est rouvert ; A11 :
     * admission, seulement si elle est le seul mouvement effectif — le séjour entier est alors annulé).
     */
    public void annuler(NatureMouvement nature, LocalDateTime moment) {
        Mouvement dernier = dernierEffectif().orElseThrow(SejourAnnule::new);
        if (dernier.nature() != nature) {
            throw new AnnulationImpossible();
        }
        int rang = mouvements.lastIndexOf(dernier);
        mouvements.set(rang, dernier.annule(moment));
    }

    /** VM-20 : l'admission a été annulée (A11) ; le séjour n'a ni localisation, ni sortie, ni durée. */
    public boolean estAnnule() {
        return dernierEffectif().isEmpty();
    }

    public Optional<LocalDateTime> sortie() {
        return dernierEffectif().filter(mouvement -> mouvement.nature() == NatureMouvement.SORTIE).map(Mouvement::debut);
    }

    /** Unité où se trouve le patient ; vide après la sortie ou l'annulation du séjour. */
    public Optional<UniteRef> localisation() {
        return dernierEffectif().filter(mouvement -> mouvement.nature() != NatureMouvement.SORTIE).map(Mouvement::unite);
    }

    private Optional<Mouvement> dernierEffectif() {
        return mouvements.reversed().stream().filter(Mouvement::estEffectif).findFirst();
    }

    private void exigerOuvertEtPosterieur(LocalDateTime moment) {
        Mouvement dernier = dernierEffectif().orElseThrow(SejourAnnule::new);
        if (dernier.nature() == NatureMouvement.SORTIE) {
            throw new SejourClos();
        }
        if (moment.isBefore(dernier.debut())) {
            throw new ChronologieInvalide();
        }
    }

    public SejourId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public ContexteSejour contexte() {
        return contexte;
    }

    public Historique historique() {
        return new Historique(mouvements);
    }
}
