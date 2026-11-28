package ca.vinaitsolution.vinamedic.consommation.domaine.service;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AntibiotiquesInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FenetreAntibiotiques;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FenetreInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Jours;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MoleculeFenetre;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Taux;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Antibiotiques reçus par un usager avant l'épisode infectieux et pendant son traitement (EF-26) : par fenêtre, chaque molécule
 * avec ses jours (DOT), ses administrations, ses DDD (mêmes règles que le calcul de population) et ses voies ; LOT de la fenêtre.
 */
public final class AntibiotiquesFenetres {

    private AntibiotiquesFenetres() {
    }

    /** Les sources sont les administrations en vigueur de l'usager couvrant les deux fenêtres. */
    public static AntibiotiquesInfection autourDe(FenetreInfection fenetre, SourcesCalcul sources) {
        return new AntibiotiquesInfection(fenetre, dans(fenetre.avant(), sources), dans(fenetre.pendant(), sources));
    }

    private static FenetreAntibiotiques dans(Jours jours, SourcesCalcul sources) {
        List<Dose> doses = sources.doses().stream().filter(dose -> jours.contient(dose.jour())).toList();
        Map<String, CumulMolecule> parMolecule = new TreeMap<>();
        for (Dose dose : doses) {
            Valorisation valorisation = ValorisationDdd.valoriser(dose, sources.molecule(dose.molecule()), sources.conversions());
            parMolecule.computeIfAbsent(dose.molecule(), code -> new CumulMolecule()).ajouter(dose, valorisation);
        }
        long lot = doses.stream().map(Dose::jour).distinct().count();
        return new FenetreAntibiotiques(jours, lot, parMolecule.entrySet().stream()
                .map(molecule -> molecule.getValue().vers(molecule.getKey())).toList());
    }

    /** Numérateurs d'une molécule dans la fenêtre. */
    private static final class CumulMolecule {

        private final Set<LocalDate> jours = new TreeSet<>();
        private final Set<String> voies = new TreeSet<>();
        private Optional<BigDecimal> ddd = Optional.empty();
        private long administrations;
        private long sansDdd;

        void ajouter(Dose dose, Valorisation valorisation) {
            administrations++;
            jours.add(dose.jour());
            voies.add(dose.voie());
            if (valorisation.nombre().isPresent()) {
                ddd = Optional.of(ddd.orElse(BigDecimal.ZERO).add(valorisation.nombre().get()));
            } else {
                sansDdd++;
            }
        }

        MoleculeFenetre vers(String molecule) {
            List<LocalDate> ordonnes = List.copyOf(jours);
            return new MoleculeFenetre(molecule, jours.size(), administrations, ddd.map(Taux::auCentieme), sansDdd,
                    new Jours(ordonnes.getFirst(), ordonnes.getLast()), new TreeSet<>(voies));
        }
    }
}
