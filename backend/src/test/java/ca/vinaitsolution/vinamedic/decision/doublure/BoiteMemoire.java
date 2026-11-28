package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.vue.UsagerADepisterVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure en mémoire de la boîte du dépistage : mêmes garanties observables que l'adaptateur — une inscription par usager
 * (réinscription : séquence avancée, essais remis à zéro), réservation datée qui écarte les usagers réservés ou non dus, retrait
 * conditionnel à la séquence lue, échec compté et repoussé.
 */
public final class BoiteMemoire implements BoiteDepistage {

    /** Clé d'une inscription. */
    private record Cle(LocataireId locataire, PatientRef patient) {
    }

    /** Inscription d'un usager. */
    private record Inscription(String cause, long sequence, int essais, Instant prochainEssai, Optional<Instant> reserveJusqua,
                               Optional<String> erreur) {
    }

    private final Map<Cle, Inscription> inscriptions = new LinkedHashMap<>();
    private final Map<Cle, LocalDate> suivis = new LinkedHashMap<>();
    private final AlertesMemoire alertes;

    public BoiteMemoire(AlertesMemoire alertes) {
        this.alertes = alertes;
    }

    /** Jour de la dernière donnée de l'usager suivi, s'il l'est. */
    public Optional<LocalDate> suivi(LocataireId locataire, PatientRef patient) {
        return Optional.ofNullable(suivis.get(new Cle(locataire, patient)));
    }

    /** Dernière erreur consignée sur l'usager inscrit. */
    public Optional<String> erreur(LocataireId locataire, PatientRef patient) {
        return Optional.ofNullable(inscriptions.get(new Cle(locataire, patient))).flatMap(Inscription::erreur);
    }

    @Override
    public void inscrire(LocataireId locataire, PatientRef patient, LocalDate jourDonnee, Instant le) {
        suivis.merge(new Cle(locataire, patient), jourDonnee, (ancien, nouveau) -> ancien.isAfter(nouveau) ? ancien : nouveau);
        inscrire(new Cle(locataire, patient), EVENEMENT, le);
    }

    @Override
    public int inscrireSuivis(LocataireId locataire, LocalDate depuis, Instant le) {
        List<Cle> recents = suivis.entrySet().stream().filter(suivi -> suivi.getKey().locataire().equals(locataire)
                && !suivi.getValue().isBefore(depuis)).map(Map.Entry::getKey).toList();
        recents.forEach(cle -> inscrire(cle, PASSAGE_QUOTIDIEN, le));
        return recents.size();
    }

    @Override
    public int inscrireReportsEchus(LocataireId locataire, LocalDate jour, Instant le) {
        List<PatientRef> usagers = alertes.usagersAuxReportsEchus(locataire, jour);
        usagers.forEach(patient -> inscrire(new Cle(locataire, patient), REPORT_ECHU, le));
        return usagers.size();
    }

    @Override
    public List<UsagerADepisterVue> reserver(LocataireId locataire, Reservation reservation) {
        Instant maintenant = reservation.maintenant();
        List<Map.Entry<Cle, Inscription>> dus = inscriptions.entrySet().stream()
                .filter(entree -> entree.getKey().locataire().equals(locataire)
                        && !entree.getValue().prochainEssai().isAfter(maintenant)
                        && entree.getValue().essais() < reservation.essaisMaximum()
                        && entree.getValue().reserveJusqua().filter(jusqua -> jusqua.isAfter(maintenant)).isEmpty())
                .sorted(Comparator.comparing(entree -> entree.getValue().prochainEssai())).limit(reservation.lot()).toList();
        dus.forEach(entree -> inscriptions.put(entree.getKey(), new Inscription(entree.getValue().cause(), entree.getValue().sequence(),
                entree.getValue().essais(), entree.getValue().prochainEssai(), Optional.of(maintenant.plus(reservation.duree())),
                entree.getValue().erreur())));
        return dus.stream().map(entree -> new UsagerADepisterVue(locataire, entree.getKey().patient(), entree.getValue().cause(),
                entree.getValue().sequence(), entree.getValue().essais())).toList();
    }

    @Override
    public boolean retirer(UsagerADepisterVue usager) {
        Cle cle = new Cle(usager.locataire(), usager.patient());
        Optional<Inscription> inscription = Optional.ofNullable(inscriptions.get(cle));
        if (inscription.filter(trouvee -> trouvee.sequence() == usager.sequence()).isPresent()) {
            inscriptions.remove(cle);
            return true;
        }
        inscription.ifPresent(trouvee -> liberer(cle, trouvee));
        return false;
    }

    @Override
    public int echouer(UsagerADepisterVue usager, Instant prochainEssai, String erreur) {
        Cle cle = new Cle(usager.locataire(), usager.patient());
        Optional<Inscription> inscription = Optional.ofNullable(inscriptions.get(cle));
        if (inscription.filter(trouvee -> trouvee.sequence() == usager.sequence()).isPresent()) {
            Inscription echouee = new Inscription(inscription.get().cause(), usager.sequence(), inscription.get().essais() + 1,
                    prochainEssai, Optional.empty(), Optional.of(erreur));
            inscriptions.put(cle, echouee);
            return echouee.essais();
        }
        inscription.ifPresent(trouvee -> liberer(cle, trouvee));
        return 0;
    }

    @Override
    public long profondeur(LocataireId locataire) {
        return inscriptions.keySet().stream().filter(cle -> cle.locataire().equals(locataire)).count();
    }

    private void inscrire(Cle cle, String cause, Instant le) {
        Inscription existante = inscriptions.get(cle);
        inscriptions.put(cle, existante == null ? new Inscription(cause, 1, 0, le, Optional.empty(), Optional.empty())
                : new Inscription(cause, existante.sequence() + 1, 0, le, existante.reserveJusqua(), Optional.empty()));
    }

    private void liberer(Cle cle, Inscription inscription) {
        inscriptions.put(cle, new Inscription(inscription.cause(), inscription.sequence(), inscription.essais(),
                inscription.prochainEssai(), Optional.empty(), inscription.erreur()));
    }
}
