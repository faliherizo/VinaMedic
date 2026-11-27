package ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresReadmission;
import ca.vinaitsolution.vinamedic.parcours.application.port.MesureReadmissions;
import ca.vinaitsolution.vinamedic.parcours.application.requete.CalculerReadmissionsRequete;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionsVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.service.TauxReadmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.DelaiReadmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PermissionParcours;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Taux de réadmission d'une installation (ST-18, règles 1 et 2) : période de sortie d'au plus 366 jours, délai de 1 à 365 jours ;
 * installation hors de la portée de l'utilisateur : aucun résultat (rien ne révèle ses séjours).
 */
public class CalculerReadmissionsGestionnaire {

    static final String PERIODE_INVALIDE = "parcours.readmissions.periode-invalide";
    static final String DELAI_INVALIDE = "parcours.readmissions.delai-invalide";
    static final long JOURS_MAXIMUM = 366;

    private final MesureReadmissions lecture;
    private final PorteeUtilisateur portee;

    public CalculerReadmissionsGestionnaire(MesureReadmissions lecture, PorteeUtilisateur portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<ReadmissionsVue> traiter(CalculerReadmissionsRequete requete) {
        DelaiReadmission delai = DelaiReadmission.ouDefaut(requete.delaiJours());
        valider(requete, delai);
        if (!portee.autorise(PermissionParcours.LIRE.code(), requete.installation().toString())) {
            return Optional.empty();
        }
        CriteresReadmission criteres = new CriteresReadmission(requete.installation(), requete.debut(), requete.fin(), delai.jours(),
                requete.pagination());
        long index = lecture.sejoursIndex(requete.locataire(), criteres);
        long readmissions = lecture.readmissions(requete.locataire(), criteres);
        Page<ReadmissionVue> detail = readmissions == 0
                ? new Page<>(List.of(), requete.pagination().page(), requete.pagination().taille(), 0)
                : lecture.detail(requete.locataire(), criteres).convertir(this::selonLaPortee);
        return Optional.of(new ReadmissionsVue(index, readmissions, TauxReadmission.pourcentage(index, readmissions), delai.jours(), detail));
    }

    /** Réadmission dans une installation hors de la portée de l'utilisateur : comptée, mais sans son lieu (MT-07). */
    private ReadmissionVue selonLaPortee(ReadmissionVue readmission) {
        boolean estVisible = readmission.installationReadmission()
                .filter(installation -> portee.autorise(PermissionParcours.LIRE.code(), installation.toString())).isPresent();
        return estVisible ? readmission : readmission.masquee();
    }

    private static void valider(CalculerReadmissionsRequete requete, DelaiReadmission delai) {
        ErreursValidation erreurs = new ErreursValidation();
        if (requete.debut() == null || requete.fin() == null || requete.fin().isBefore(requete.debut())
                || ChronoUnit.DAYS.between(requete.debut(), requete.fin()) >= JOURS_MAXIMUM) {
            erreurs.ajouter("periode", PERIODE_INVALIDE);
        }
        if (!delai.estValide()) {
            erreurs.ajouter("delaiJours", DELAI_INVALIDE);
        }
        erreurs.verifier();
    }
}
