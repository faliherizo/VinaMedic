package ca.vinaitsolution.vinamedic.consommation.domaine.service;

import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AxeRegroupement;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CleLigne;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FiltresConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Lieu;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Molecule;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MotifNonCalculable;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ResultatConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Valorisation;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * DDD, DOT et LOT pour 1 000 jours-présence d'une population et d'une période (EF-08, ADR 0047), en total et ventilés selon les
 * axes demandés. Service pur : les sources sont lues avant ; une administration non calculable est comptée à part, par motif,
 * jamais ignorée en silence. Au plus {@value #LIGNES_MAXIMUM} lignes.
 */
public final class CalculConsommation {

    public static final int LIGNES_MAXIMUM = 10_000;

    private final DemandeConsommation demande;
    private final SourcesCalcul sources;
    private final AttributionDoses attribution;
    private final Map<Lieu, Long> jours;
    private final Cumul total = new Cumul();
    private final Map<CleLigne, Cumul> lignes = new HashMap<>();
    private final Map<MotifNonCalculable, Signalement> signalements = new EnumMap<>(MotifNonCalculable.class);

    private CalculConsommation(DemandeConsommation demande, SourcesCalcul sources) {
        this.demande = demande;
        this.sources = sources;
        this.attribution = new AttributionDoses(sources.presences());
        Map<Lieu, Long> recenses = new HashMap<>(RecensementJours.jours(sources.presences(), demande.periode()));
        recenses.keySet().removeIf(lieu -> !demande.filtres().retient(lieu));
        this.jours = Map.copyOf(recenses);
    }

    public static ResultatConsommation calculer(DemandeConsommation demande, SourcesCalcul sources) {
        CalculConsommation calcul = new CalculConsommation(demande, sources);
        sources.doses().forEach(calcul::ajouter);
        return calcul.resultat();
    }

    private void ajouter(Dose dose) {
        FiltresConsommation filtres = demande.filtres();
        Molecule molecule = sources.molecule(dose.molecule());
        if (!demande.periode().contient(dose.jour()) || !filtres.retient(molecule) || !filtres.retientVoie(dose.voie())
                || !filtres.retientMedecin(dose.medecin())) {
            return;
        }
        Optional<Lieu> lieu = attribution.lieuDe(dose);
        if (lieu.isEmpty()) {
            signalerHorsSejour(molecule);
            return;
        }
        if (filtres.retient(lieu.get())) {
            compter(dose, molecule, lieu.get());
        }
    }

    /**
     * Hors séjour connu : population inconnue. Sous un filtre de lieu, rien ne rattache la dose à la population filtrée : elle est
     * signalée à part, au niveau du tenant, jamais imputée à un lieu ni ignorée en silence.
     */
    private void signalerHorsSejour(Molecule molecule) {
        signaler(demande.filtres().restreintLesLieux() ? MotifNonCalculable.HORS_SEJOUR_NON_ATTRIBUABLE
                : MotifNonCalculable.SEJOUR_INCONNU, molecule);
    }

    private void compter(Dose dose, Molecule molecule, Lieu lieu) {
        Valorisation valorisation = ValorisationDdd.valoriser(dose, molecule, sources.conversions());
        valorisation.motif().ifPresent(motif -> signaler(motif, molecule));
        total.ajouter(dose, valorisation);
        if (!demande.axes().isEmpty()) {
            lignes.computeIfAbsent(CleLigne.de(demande.axes(), lieu, molecule, dose), cle -> new Cumul())
                    .ajouter(dose, valorisation);
        }
    }

    private void signaler(MotifNonCalculable motif, Molecule molecule) {
        signalements.computeIfAbsent(motif, cle -> new Signalement()).ajouter(molecule.code());
    }

    private ResultatConsommation resultat() {
        if (AxeRegroupement.sontDesLieux(demande.axes())) {
            jours.keySet().forEach(lieu -> lignes.computeIfAbsent(CleLigne.duLieu(demande.axes(), lieu), cle -> new Cumul()));
        }
        if (lignes.size() > LIGNES_MAXIMUM) {
            throw new VolumeDepasse();
        }
        long joursTotal = jours.values().stream().mapToLong(Long::longValue).sum();
        List<ResultatConsommation.Ligne> rendues = new TreeMap<>(lignes).entrySet().stream()
                .map(ligne -> ligne(ligne.getKey(), ligne.getValue())).toList();
        List<ResultatConsommation.NonCalculable> nonCalculables = signalements.entrySet().stream()
                .map(signalement -> signalement.getValue().vers(signalement.getKey())).toList();
        return new ResultatConsommation(joursTotal, total.indicateurs(joursTotal), rendues, nonCalculables);
    }

    private ResultatConsommation.Ligne ligne(CleLigne cle, Cumul cumul) {
        long joursLigne = jours.entrySet().stream().filter(lieu -> appartient(lieu.getKey(), cle))
                .mapToLong(Map.Entry::getValue).sum();
        return new ResultatConsommation.Ligne(cle, joursLigne, cumul.indicateurs(joursLigne));
    }

    /** Le lieu appartient-il à la population de la ligne (son installation et son unité, si la ligne les porte) ? */
    private static boolean appartient(Lieu lieu, CleLigne cle) {
        return cle.installation().map(lieu.installation()::equals).orElse(true)
                && cle.unite().map(lieu.unite()::equals).orElse(true);
    }

    /** Administrations d'un motif et molécules en cause. */
    private static final class Signalement {

        private final Set<String> molecules = new TreeSet<>();
        private long administrations;

        void ajouter(String molecule) {
            administrations++;
            molecules.add(molecule);
        }

        ResultatConsommation.NonCalculable vers(MotifNonCalculable motif) {
            return new ResultatConsommation.NonCalculable(motif, administrations, new TreeSet<>(molecules));
        }
    }
}
