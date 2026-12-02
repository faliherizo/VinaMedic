package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LaboratoireLecture;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.LotEvenementsVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.HistoriqueTropVolumineux;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Doublure en mémoire des ports du laboratoire ; mêmes contrats que les adaptateurs JPA (LaboratoireRepositoryContrat,
 * ResultatsPatientContrat, LectureEvenementsContrat).
 */
public final class LaboratoireMemoire implements ResultatRepository, ParametresLaboratoireRepository, LaboratoireLecture,
        ResultatsPatient, LectureEvenements {

    private final Map<String, Resultat> resultats = new HashMap<>();
    private final Map<LocataireId, ParametresLaboratoire> parametres = new HashMap<>();

    @Override
    public void ajouter(Resultat resultat) {
        if (resultats.putIfAbsent(cle(resultat.locataire(), resultat.rattachement().origine()), copie(resultat)) != null) {
            throw new ReceptionConcurrente();
        }
    }

    @Override
    public void mettreAJour(Resultat resultat) {
        resultats.put(cle(resultat.locataire(), resultat.rattachement().origine()), copie(resultat));
    }

    @Override
    public Optional<Resultat> parOrigine(LocataireId locataire, OrigineResultat origine) {
        return Optional.ofNullable(resultats.get(cle(locataire, origine))).map(LaboratoireMemoire::copie);
    }

    @Override
    public ParametresLaboratoire charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire))
                .map(courants -> new ParametresLaboratoire(locataire, courants.designation()))
                .orElseGet(() -> ParametresLaboratoire.initiaux(locataire));
    }

    @Override
    public void enregistrer(ParametresLaboratoire courants) {
        parametres.put(courants.locataire(), new ParametresLaboratoire(courants.locataire(), courants.designation()));
    }

    @Override
    public Page<ResultatVue> resultats(LocataireId locataire, PatientRef patient, Pagination pagination) {
        List<ResultatVue> tous = resultats.values().stream()
                .filter(resultat -> resultat.locataire().equals(locataire)
                        && resultat.rattachement().patient().equals(patient))
                .sorted(Comparator.comparing((Resultat resultat) -> resultat.versions().getFirst().recuLe()).reversed()
                        .thenComparing(resultat -> resultat.id().valeur()))
                .map(LaboratoireMemoire::vue).toList();
        return new Page<>(tous.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), tous.size());
    }

    @Override
    public List<CulturePublieeVue> cultures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite) {
        return exigerLaLimite(limite, duPatient(locataire, patientId)
                .filter(resultat -> resultat.courante().constats().classement().estCultureAPartEntiere()
                        && (periode.contient(resultat.courante().constats().preleveLe())
                        || resultat.versions().stream().anyMatch(version -> periode.contientReception(version.recuLe()))))
                .map(LaboratoireMemoire::culture).toList());
    }

    @Override
    public List<MesurePublieeVue> mesures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite) {
        return exigerLaLimite(limite, courantes(locataire, patientId, periode)
                .flatMap(resultat -> resultat.courante().constats().mesures().stream().map(mesure -> new MesurePublieeVue(
                        resultat.id().valeur(), mesure.analyse().valeur(), mesure.valeur().valeur(), mesure.valeur().nombre(),
                        mesure.unite(), resultat.courante().statut().name(), resultat.courante().constats().preleveLe())))
                .toList());
    }

    @Override
    public LotEvenementsVue lire(LocataireId locataire, Fenetre fenetre, Set<UUID> analyses, int limite) {
        List<LotEvenementsVue.Evenement> lus = resultats.values().stream()
                .filter(resultat -> resultat.locataire().equals(locataire) && dansLaFenetre(resultat.courante(), fenetre))
                .sorted(Comparator.comparing((Resultat resultat) -> resultat.courante().constats().preleveLe())
                        .thenComparing(resultat -> resultat.id().valeur()))
                .flatMap(resultat -> resultat.courante().constats().classement().evenements().stream().map(ValeurRef::valeur)
                        .filter(analyses::contains).sorted().map(analyse -> new LotEvenementsVue.Evenement(
                                resultat.rattachement().patient().valeur(), resultat.courante().sejour().map(SejourRef::valeur), analyse,
                                resultat.courante().constats().preleveLe())))
                .toList();
        return lus.size() > limite ? new LotEvenementsVue(lus.subList(0, limite), true) : new LotEvenementsVue(lus, false);
    }

    private static boolean dansLaFenetre(VersionResultat version, Fenetre fenetre) {
        return !version.constats().preleveLe().isBefore(fenetre.debut()) && version.constats().preleveLe().isBefore(fenetre.fin());
    }

    private Stream<Resultat> courantes(LocataireId locataire, String patientId, PeriodeResultatsVue periode) {
        return duPatient(locataire, patientId).filter(resultat -> periode.contient(resultat.courante().constats().preleveLe()));
    }

    private Stream<Resultat> duPatient(LocataireId locataire, String patientId) {
        return resultats.values().stream()
                .filter(resultat -> resultat.locataire().equals(locataire)
                        && resultat.rattachement().patient().valeur().toString().equals(patientId))
                .sorted(Comparator.comparing((Resultat resultat) -> resultat.courante().constats().preleveLe())
                        .thenComparing(resultat -> resultat.id().valeur()));
    }

    private static CulturePublieeVue culture(Resultat resultat) {
        List<VersionResultat> versions = resultat.versions();
        return new CulturePublieeVue(resultat.id().valeur(), resultat.courante().constats().specimen().valeur(),
                resultat.courante().constats().preleveLe(), IntStream.range(0, versions.size())
                .mapToObj(rang -> new CulturePublieeVue.Version(rang + 1, versions.get(rang).statut().name(),
                        versions.get(rang).recuLe(), versions.get(rang).constats().organismes().stream().map(ValeurRef::valeur)
                        .toList())).toList());
    }

    private static <T> List<T> exigerLaLimite(int limite, List<T> lus) {
        if (lus.size() > Math.clamp(limite, 1, LIMITE_MAXIMALE)) {
            throw new HistoriqueTropVolumineux();
        }
        return lus;
    }

    private static ResultatVue vue(Resultat resultat) {
        List<VersionResultat> versions = resultat.versions();
        return new ResultatVue(resultat.id().valeur(), resultat.rattachement().patient().valeur(),
                resultat.rattachement().origine().systemeSource(), resultat.rattachement().origine().identifiant(),
                IntStream.range(0, versions.size()).mapToObj(rang -> versionVue(rang + 1, versions.get(rang))).toList());
    }

    private static ResultatVue.VersionVue versionVue(int numero, VersionResultat version) {
        return new ResultatVue.VersionVue(numero, version.statut().name(), version.sejour().map(SejourRef::valeur),
                version.constats().specimen().valeur(), version.constats().organismes().stream().map(ValeurRef::valeur)
                .toList(), version.constats().preleveLe(), version.recuLe());
    }

    private static Resultat copie(Resultat resultat) {
        return new Resultat(resultat.id(), resultat.locataire(), resultat.rattachement(), resultat.versions());
    }

    private static String cle(LocataireId locataire, OrigineResultat origine) {
        return locataire.valeur() + "/" + origine.systemeSource() + "/" + origine.identifiant();
    }
}
