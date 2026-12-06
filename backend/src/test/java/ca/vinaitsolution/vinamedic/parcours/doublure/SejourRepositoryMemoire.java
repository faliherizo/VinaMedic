package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourPublieVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourDejaExistant;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Doublure du dépôt des séjours et du port publié de la ligne du temps : mêmes contrats que les adaptateurs JPA (unicité du numéro
 * de visite par installation ; SejoursPatientContrat).
 */
public class SejourRepositoryMemoire implements SejourRepository, SejoursPatient {

    private final List<Sejour> sejours = new ArrayList<>();

    @Override
    public void ajouter(Sejour sejour) {
        if (parNumero(sejour.locataire(), sejour.contexte().installation(), sejour.contexte().numero()).isPresent()) {
            throw new SejourDejaExistant();
        }
        sejours.add(copie(sejour));
    }

    @Override
    public void mettreAJour(Sejour sejour) {
        sejours.removeIf(existant -> existant.id().equals(sejour.id()));
        sejours.add(copie(sejour));
    }

    @Override
    public Optional<Sejour> parNumero(LocataireId locataire, InstallationRef installation, NumeroVisite numero) {
        return sejours.stream().filter(sejour -> sejour.locataire().equals(locataire)
                        && sejour.contexte().installation().equals(installation) && sejour.contexte().numero().equals(numero))
                .findFirst().map(SejourRepositoryMemoire::copie);
    }

    @Override
    public List<SejourPublieVue> chevauchant(LocataireId locataire, String patientId, LocalDate du, LocalDate au) {
        return actifs().stream().filter(sejour -> sejour.locataire().equals(locataire)
                        && sejour.contexte().patient().valeur().toString().equals(patientId))
                .map(sejour -> new SejourPublieVue(sejour.id().valeur(), sejour.contexte().installation().valeur(),
                        sejour.historique().mouvements().getFirst().debut(), sejour.sortie()))
                .filter(sejour -> sejour.chevauche(du, au))
                .sorted(Comparator.comparing(SejourPublieVue::admisLe)).toList();
    }

    public List<Sejour> tous() {
        return List.copyOf(sejours);
    }

    /** Séjours lus par les ports de lecture : un séjour annulé (A11, VM-20) en est exclu, comme en SQL ({@code annule_le IS NULL}). */
    public List<Sejour> actifs() {
        return sejours.stream().filter(sejour -> !sejour.estAnnule()).toList();
    }

    private static Sejour copie(Sejour sejour) {
        Sejour copie = new Sejour(sejour.id(), sejour.locataire(), sejour.contexte(), sejour.historique());
        copie.completerContexte(sejour.clinique());
        copie.fixerProfil(sejour.profil());
        return copie;
    }
}
