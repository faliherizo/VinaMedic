package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HistoriqueIncoherent;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.SejourRef;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Doublure de l'historique des administrations et de ses lectures ; même contrat que les adaptateurs JPA et SQL. */
public final class AdministrationsMemoire implements AdministrationRepository, AdministrationLecture, AdministrationsPatient {

    private final List<Administration> lignes = new ArrayList<>();
    private final ReferentielAntimicrobiens antimicrobiens;

    public AdministrationsMemoire(ReferentielAntimicrobiens antimicrobiens) {
        this.antimicrobiens = antimicrobiens;
    }

    @Override
    public Optional<Administration> enVigueur(LocataireId locataire, OrigineAdministration.CleSource cle) {
        List<Administration> enVigueur = du(locataire).filter(ligne -> ligne.origine().cle().equals(cle) && estEnVigueur(ligne))
                .toList();
        if (enVigueur.size() > 1) {
            throw new HistoriqueIncoherent();
        }
        return enVigueur.stream().findFirst();
    }

    @Override
    public boolean estDejaRecue(LocataireId locataire, OrigineAdministration.CleSource cle) {
        return du(locataire).anyMatch(ligne -> ligne.origine().cle().equals(cle) && ligne.action() == ActionAdministration.AJOUT);
    }

    /** Mêmes unicités que la base : un ajout par clé, une clôture par ligne. */
    @Override
    public void ajouter(Administration administration) {
        boolean clotureDejaPosee = administration.cloture().filter(cloturee -> du(administration.locataire())
                .anyMatch(ligne -> ligne.cloture().equals(Optional.of(cloturee)))).isPresent();
        boolean ajoutDejaRecu = administration.action() == ActionAdministration.AJOUT
                && estDejaRecue(administration.locataire(), administration.origine().cle());
        if (clotureDejaPosee || ajoutDejaRecu) {
            throw new ReceptionConcurrente();
        }
        lignes.add(administration);
    }

    /** Ligne ajoutée sans contrôle, pour simuler un historique corrompu (au moins deux lignes en vigueur). */
    public void forcer(Administration administration) {
        lignes.add(administration);
    }

    @Override
    public Page<AdministrationVue> duPatient(LocataireId locataire, PatientRef patient, PeriodeJours periode,
                                             Pagination pagination) {
        List<AdministrationVue> vues = recues(locataire, patient, periode.premierJour(), periode.dernierJour())
                .sorted(Comparator.comparing((Administration ligne) -> ligne.faits().administreeLe())
                        .thenComparing(ligne -> ligne.id().valeur()).reversed())
                .map(ligne -> vue(locataire, ligne)).toList();
        return page(vues, pagination);
    }

    @Override
    public Page<AdministrationPublieeVue> enVigueur(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                                    Pagination pagination) {
        List<AdministrationPublieeVue> vues = enVigueurDu(locataire, patientId, periode)
                .sorted(Comparator.comparing((Administration ligne) -> ligne.faits().administreeLe())
                        .thenComparing(ligne -> ligne.id().valeur()))
                .map(AdministrationsMemoire::publiee).toList();
        return page(vues, pagination);
    }

    @Override
    public Page<ConsommationJourVue> parJour(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                             Pagination pagination) {
        Map<String, List<Administration>> groupes = new TreeMap<>();
        enVigueurDu(locataire, patientId, periode).forEach(ligne -> groupes.computeIfAbsent(String.join("|",
                ligne.jour().toString(), ligne.faits().dose().code().valeur(), ligne.faits().dose().voie().code(),
                ligne.faits().dose().unite().code()), cle -> new ArrayList<>()).add(ligne));
        List<ConsommationJourVue> vues = groupes.values().stream().map(AdministrationsMemoire::consommation).toList();
        return page(vues, pagination);
    }

    private Stream<Administration> du(LocataireId locataire) {
        return lignes.stream().filter(ligne -> ligne.locataire().equals(locataire));
    }

    private boolean estEnVigueur(Administration ligne) {
        return ligne.action() != ActionAdministration.ANNULATION && cloture(ligne).isEmpty();
    }

    private Optional<Administration> cloture(Administration ligne) {
        return du(ligne.locataire()).filter(autre -> autre.cloture().equals(Optional.of(ligne.id()))).findFirst();
    }

    private Stream<Administration> recues(LocataireId locataire, PatientRef patient, LocalDate premier, LocalDate dernier) {
        return du(locataire).filter(ligne -> ligne.faits().patient().equals(patient)
                && ligne.action() != ActionAdministration.ANNULATION && !ligne.jour().isBefore(premier)
                && !ligne.jour().isAfter(dernier));
    }

    private Stream<Administration> enVigueurDu(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode) {
        return du(locataire).filter(ligne -> ligne.faits().patient().valeur().toString().equals(patientId))
                .filter(ligne -> !ligne.jour().isBefore(periode.du()) && !ligne.jour().isAfter(periode.au()))
                .filter(this::estEnVigueur);
    }

    private AdministrationVue vue(LocataireId locataire, Administration ligne) {
        AntimicrobienPublieVue molecule = antimicrobiens.parCode(locataire, ligne.faits().dose().code().valeur()).orElseThrow();
        String etat = cloture(ligne).map(close -> close.action() == ActionAdministration.ANNULATION ? "ANNULEE" : "REMPLACEE")
                .orElse("EN_VIGUEUR");
        return new AdministrationVue(ligne.id().valeur(), new AdministrationVue.Molecule(molecule.id(), molecule.code(),
                molecule.abreviation(), molecule.libelles()), ligne.faits().dose().quantite().valeur(),
                ligne.faits().dose().unite().code(), ligne.faits().dose().voie().code(), ligne.faits().administreeLe(), ligne.jour(),
                ligne.faits().prescription().frequence(), ligne.faits().prescription().ordonnance(),
                ligne.origine().cle().identifiant(), ligne.faits().sejour().map(SejourRef::valeur), etat, ligne.recueLe());
    }

    private static AdministrationPublieeVue publiee(Administration ligne) {
        return new AdministrationPublieeVue(ligne.id().valeur(), ligne.faits().sejour().map(SejourRef::valeur),
                ligne.faits().dose().code().valeur(), ligne.faits().dose().quantite().valeur(), ligne.faits().dose().unite().code(),
                ligne.faits().dose().voie().code(), ligne.faits().administreeLe(), ligne.jour(),
                ligne.faits().prescription().frequence());
    }

    private static ConsommationJourVue consommation(List<Administration> groupe) {
        Administration premiere = groupe.getFirst();
        BigDecimal total = groupe.stream().map(ligne -> ligne.faits().dose().quantite().valeur())
                .reduce(BigDecimal.ZERO, BigDecimal::add).stripTrailingZeros();
        return new ConsommationJourVue(premiere.jour(), premiere.faits().dose().code().valeur(),
                premiere.faits().dose().voie().code(), premiere.faits().dose().unite().code(),
                total.scale() < 0 ? total.setScale(0) : total, groupe.size());
    }

    private static <T> Page<T> page(List<T> vues, Pagination pagination) {
        return new Page<>(vues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), vues.size());
    }

    /** Lignes de l'historique dans l'ordre d'ajout (observation par les essais). */
    public List<Administration> lignes() {
        return List.copyOf(lignes);
    }

    /** Une ligne de cet identifiant. */
    public Optional<Administration> ligne(AdministrationId id) {
        return lignes.stream().filter(ligne -> ligne.id().equals(id)).findFirst();
    }
}
