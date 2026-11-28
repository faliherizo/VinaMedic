package ca.vinaitsolution.vinamedic.consommation.domaine.service;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Indicateurs;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Taux;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Numérateurs d'une ligne en cours de calcul : DDD exactes, couples distincts (usager, jour, molécule) pour DOT et (usager, jour)
 * pour LOT, administrations comptées et celles qui manquent au numérateur DDD. Les ensembles de hachage rendent le calcul linéaire.
 */
final class Cumul {

    private final Set<JourMolecule> joursMolecules = new HashSet<>();
    private final Set<JourPatient> joursPatients = new HashSet<>();
    private BigDecimal ddd = BigDecimal.ZERO;
    private long administrations;
    private long sansDdd;

    void ajouter(Dose dose, Valorisation valorisation) {
        administrations++;
        if (valorisation.nombre().isPresent()) {
            ddd = ddd.add(valorisation.nombre().get());
        } else {
            sansDdd++;
        }
        joursMolecules.add(new JourMolecule(dose.patient(), dose.jour(), dose.molecule()));
        joursPatients.add(new JourPatient(dose.patient(), dose.jour()));
    }

    /** Indicateurs de la ligne pour ces jours-présence : taux arrondis une seule fois, à la fin. */
    Indicateurs indicateurs(long joursPresence) {
        BigDecimal dot = BigDecimal.valueOf(joursMolecules.size());
        BigDecimal lot = BigDecimal.valueOf(joursPatients.size());
        return new Indicateurs(Taux.auCentieme(ddd), joursMolecules.size(), joursPatients.size(),
                new Indicateurs.Taux1000(Taux.pour1000(ddd, joursPresence), Taux.pour1000(dot, joursPresence),
                        Taux.pour1000(lot, joursPresence)), administrations, sansDdd);
    }

    private record JourMolecule(UUID patient, LocalDate jour, String molecule) {
    }

    private record JourPatient(UUID patient, LocalDate jour) {
    }
}
