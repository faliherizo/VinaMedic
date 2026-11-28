package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammePublieVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PeriodePrelevementVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreIsolatsVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.HistoriqueTropVolumineux;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Doublure en mémoire des ports de la microbiologie, au même contrat observable que les adaptateurs (contrats partagés) : ajout
 * seul, tenant cloisonné, version courante publiée, identifiants mal formés valant « aucun résultat ».
 */
public final class AntibiogrammesMemoire implements AntibiogrammeRepository, AntibiogrammeLecture, HistoriqueAntibiogrammes {

    private final List<Antibiogramme> enregistres = new ArrayList<>();

    @Override
    public Optional<Antibiogramme> parIsolat(LocataireId locataire, ResultatRef resultat, NumeroIsolat isolat) {
        return enregistres.stream().filter(antibiogramme -> antibiogramme.locataire().equals(locataire)
                && antibiogramme.rattachement().resultat().equals(resultat) && antibiogramme.rattachement().isolat().equals(isolat))
                .findFirst().map(AntibiogrammesMemoire::copie);
    }

    @Override
    public List<Antibiogramme> parOrigine(LocataireId locataire, OrigineAntibiogramme origine) {
        return enregistres.stream().filter(antibiogramme -> antibiogramme.locataire().equals(locataire)
                && antibiogramme.rattachement().origine().equals(origine))
                .sorted(Comparator.comparing(antibiogramme -> antibiogramme.rattachement().isolat().valeur()))
                .map(AntibiogrammesMemoire::copie).toList();
    }

    @Override
    public void ajouter(Antibiogramme antibiogramme) {
        Antibiogramme.Rattachement rattachement = antibiogramme.rattachement();
        if (parIsolat(antibiogramme.locataire(), rattachement.resultat(), rattachement.isolat()).isPresent()) {
            throw new ReceptionConcurrente();
        }
        enregistres.add(copie(antibiogramme));
    }

    @Override
    public void ajouterVersion(Antibiogramme antibiogramme) {
        Antibiogramme enregistre = enregistres.stream().filter(present -> present.id().equals(antibiogramme.id())
                && present.locataire().equals(antibiogramme.locataire())).findFirst().orElseThrow(ReceptionConcurrente::new);
        if (enregistre.versions().size() != antibiogramme.versions().size() - 1) {
            throw new ReceptionConcurrente();
        }
        enregistres.set(enregistres.indexOf(enregistre), copie(antibiogramme));
    }

    @Override
    public Page<AntibiogrammeVue> duPatient(LocataireId locataire, PatientRef patient, Pagination pagination) {
        List<Antibiogramme> retenus = enregistres.stream().filter(antibiogramme -> antibiogramme.locataire().equals(locataire)
                && antibiogramme.rattachement().patient().equals(patient)).toList();
        Map<UUID, Instant> dernieres = retenus.stream().collect(Collectors.toMap(
                antibiogramme -> antibiogramme.rattachement().resultat().valeur(), antibiogramme -> antibiogramme.versions().getFirst()
                        .recuLe(), (une, autre) -> une.isAfter(autre) ? une : autre));
        List<UUID> cultures = dernieres.keySet().stream().sorted(Comparator.comparing((UUID culture) -> dernieres.get(culture))
                .reversed().thenComparing(Comparator.naturalOrder())).skip(pagination.decalage()).limit(pagination.taille()).toList();
        return new Page<>(cultures.stream().flatMap(culture -> retenus.stream()
                        .filter(antibiogramme -> antibiogramme.rattachement().resultat().valeur().equals(culture))
                        .sorted(Comparator.comparing(antibiogramme -> antibiogramme.rattachement().isolat().valeur())))
                .map(AntibiogrammesMemoire::vue).toList(), pagination.page(), pagination.taille(), dernieres.size());
    }

    @Override
    public List<AntibiogrammePublieVue> duPatient(LocataireId locataire, String patientId, PeriodePrelevementVue periode, int limite) {
        return publier(locataire, periode, limite,
                antibiogramme -> antibiogramme.rattachement().patient().valeur().toString().equals(patientId));
    }

    @Override
    public List<AntibiogrammePublieVue> isolatsTestes(LocataireId locataire, PerimetreIsolatsVue perimetre, int limite) {
        return publier(locataire, perimetre.periode(), limite, antibiogramme -> antibiogramme.courante().statut()
                != StatutAntibiogramme.RETIRE && perimetre.installationId()
                .map(installation -> antibiogramme.rattachement().installation().toString().equals(installation)).orElse(true)
                && perimetre.typeSpecimenId().map(specimen -> antibiogramme.courante().constats().typeSpecimen().toString()
                .equals(specimen)).orElse(true));
    }

    private List<AntibiogrammePublieVue> publier(LocataireId locataire, PeriodePrelevementVue periode, int limite,
                                                 Predicate<Antibiogramme> filtre) {
        List<AntibiogrammePublieVue> publies = enregistres.stream()
                .filter(antibiogramme -> antibiogramme.locataire().equals(locataire)).filter(filtre)
                .filter(antibiogramme -> !antibiogramme.courante().constats().preleveLe().isBefore(periode.debut())
                        && antibiogramme.courante().constats().preleveLe().isBefore(periode.fin()))
                .sorted(Comparator.comparing((Antibiogramme antibiogramme) -> antibiogramme.courante().constats().preleveLe())
                        .thenComparing(antibiogramme -> antibiogramme.id().valeur()))
                .map(AntibiogrammesMemoire::publie).toList();
        if (publies.size() > Math.clamp(limite, 1, LIMITE_MAXIMALE)) {
            throw new HistoriqueTropVolumineux();
        }
        return publies;
    }

    private static Antibiogramme copie(Antibiogramme antibiogramme) {
        return new Antibiogramme(antibiogramme.id(), antibiogramme.locataire(), antibiogramme.rattachement(),
                antibiogramme.versions());
    }

    private static AntibiogrammeVue vue(Antibiogramme antibiogramme) {
        return new AntibiogrammeVue(antibiogramme.id().valeur(), antibiogramme.rattachement().resultat().valeur(),
                antibiogramme.rattachement().origine().identifiant(), antibiogramme.rattachement().isolat().valeur(),
                antibiogramme.versions().stream().map(version -> new AntibiogrammeVue.VersionVue(version.numero(),
                        version.statut().name(), version.constats().organisme(), version.constats().typeSpecimen(),
                        version.constats().sejour(), version.constats().preleveLe(), version.recuLe(), lignes(version))).toList());
    }

    private static AntibiogrammePublieVue publie(Antibiogramme antibiogramme) {
        VersionAntibiogramme courante = antibiogramme.courante();
        return new AntibiogrammePublieVue(antibiogramme.id().valeur(), antibiogramme.rattachement().resultat().valeur(),
                antibiogramme.rattachement().patient().valeur(), courante.constats().sejour(),
                antibiogramme.rattachement().installation(), courante.constats().organisme(), courante.constats().typeSpecimen(),
                courante.statut().name(), courante.numero(), courante.constats().preleveLe(), lignes(courante));
    }

    private static List<AntibiogrammeVue.SensibiliteVue> lignes(VersionAntibiogramme version) {
        return version.constats().sensibilites().stream().map(AntibiogrammesMemoire::ligne).toList();
    }

    private static AntibiogrammeVue.SensibiliteVue ligne(Sensibilite sensibilite) {
        return new AntibiogrammeVue.SensibiliteVue(sensibilite.antimicrobien().valeur(), sensibilite.interpretation().name(),
                sensibilite.valeur().map(ValeurMesuree::valeur), sensibilite.unite(), sensibilite.methode());
    }

    /** Antibiogrammes enregistrés (copies), pour la doublure de l'antibiogramme cumulé. */
    public List<Antibiogramme> tous() {
        return enregistres.stream().map(AntibiogrammesMemoire::copie).toList();
    }

    /** Identifiants des antibiogrammes enregistrés, pour les essais. */
    public List<UUID> identifiants() {
        return enregistres.stream().map(antibiogramme -> antibiogramme.id().valeur()).toList();
    }
}
