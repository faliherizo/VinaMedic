package ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresSejours;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejourLecture;
import ca.vinaitsolution.vinamedic.parcours.application.requete.ListerSejoursInstallationRequete;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PermissionParcours;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * Liste des séjours d'une installation de la portée (ST-16 a, règle 6) : période d'admission d'au plus 366 jours, durées positives et
 * ordonnées ; spécialité et raison traduites à la lecture. Installation hors portée : page vide. Un séjour en cours dure jusqu'à la fin
 * du jour de l'horloge (durées en jours entiers).
 */
public class ListerSejoursInstallationGestionnaire {

    static final String PERIODE_INVALIDE = "parcours.sejours.periode-invalide";
    static final String DUREE_INVALIDE = "parcours.sejours.duree-invalide";
    static final String AGE_INVALIDE = "parcours.sejours.age-invalide";
    static final long JOURS_MAXIMUM = 366;

    private final SejourLecture lecture;
    private final PorteeUtilisateur portee;
    private final TraductionCliniqueGestionnaire traduction;
    private final Horloge horloge;

    public ListerSejoursInstallationGestionnaire(SejourLecture lecture, PorteeUtilisateur portee, TraductionCliniqueGestionnaire traduction,
                                                 Horloge horloge) {
        this.lecture = lecture;
        this.portee = portee;
        this.traduction = traduction;
        this.horloge = horloge;
    }

    public Page<SejourListeVue> traiter(ListerSejoursInstallationRequete requete) {
        valider(requete);
        ListerSejoursInstallationRequete.Affichage affichage = requete.affichage();
        if (!portee.autorise(PermissionParcours.LIRE.code(), requete.installation().toString())) {
            return new Page<>(List.of(), affichage.pagination().page(), affichage.pagination().taille(), 0);
        }
        Page<SejourListeVue> page = lecture.sejours(requete.locataire(), new CriteresSejours(requete.installation(), requete.periode(),
                requete.filtres(), affichage.tri(), affichage.pagination(), horloge.aujourdhui().plusDays(1).atStartOfDay()));
        UnaryOperator<CliniqueVue> traducteur = traduction.traducteur(requete.locataire());
        return page.convertir(sejour -> sejour.avecClinique(traducteur.apply(sejour.clinique())));
    }

    private static void valider(ListerSejoursInstallationRequete requete) {
        ErreursValidation erreurs = new ErreursValidation();
        CriteresSejours.Periode periode = requete.periode();
        if (periode.debut() == null || periode.fin() == null || periode.fin().isBefore(periode.debut())
                || ChronoUnit.DAYS.between(periode.debut(), periode.fin()) >= JOURS_MAXIMUM) {
            erreurs.ajouter("periode", PERIODE_INVALIDE);
        }
        CriteresSejours.Filtres filtres = requete.filtres();
        if (!estDureeValide(filtres)) {
            erreurs.ajouter("duree", DUREE_INVALIDE);
        }
        if (!estAgeValide(filtres.profil())) {
            erreurs.ajouter("age", AGE_INVALIDE);
        }
        erreurs.verifier();
    }

    private static boolean estDureeValide(CriteresSejours.Filtres filtres) {
        boolean negative = filtres.dureeMinimale().filter(jours -> jours < 0).isPresent() || filtres.dureeMaximale().filter(jours -> jours < 0).isPresent();
        boolean inversee = filtres.dureeMinimale().isPresent() && filtres.dureeMaximale().isPresent()
                && filtres.dureeMinimale().get() > filtres.dureeMaximale().get();
        return !negative && !inversee;
    }

    /** ST-20 : âges de 0 à 150, minimum au plus égal au maximum. */
    private static boolean estAgeValide(CriteresSejours.Profil profil) {
        boolean horsBornes = Stream.of(profil.ageMinimal(), profil.ageMaximal()).flatMap(Optional::stream)
                .anyMatch(age -> age < 0 || age > ProfilAdmission.AGE_MAXIMAL);
        boolean inverse = profil.ageMinimal().isPresent() && profil.ageMaximal().isPresent() && profil.ageMinimal().get() > profil.ageMaximal().get();
        return !horsBornes && !inverse;
    }
}
