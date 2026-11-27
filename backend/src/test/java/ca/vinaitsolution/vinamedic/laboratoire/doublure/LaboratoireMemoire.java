package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LaboratoireLecture;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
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
import java.util.stream.IntStream;

/** Doublure en mémoire des ports du laboratoire ; mêmes contrats que les adaptateurs JPA (LaboratoireRepositoryContrat). */
public final class LaboratoireMemoire implements ResultatRepository, ParametresLaboratoireRepository, LaboratoireLecture {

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
