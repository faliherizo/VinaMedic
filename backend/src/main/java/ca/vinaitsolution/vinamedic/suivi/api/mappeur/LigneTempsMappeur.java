package ca.vinaitsolution.vinamedic.suivi.api.mappeur;

import ca.vinaitsolution.vinamedic.suivi.api.dto.AnalyseLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.AntibiotiqueLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.CultureLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.IsolatLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.JourAdministreReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.LibelleLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.LigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.MesureLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.SejourLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.SensibiliteLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.VersionCultureLigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.application.vue.LigneTempsVue;

/** Vue composée de la ligne du temps vers la réponse de l'API ; un facultatif absent devient {@code null}. */
public final class LigneTempsMappeur {

    private LigneTempsMappeur() {
    }

    public static LigneTempsReponse ligneTemps(LigneTempsVue vue) {
        return new LigneTempsReponse(vue.patient(), vue.du(), vue.au(),
                vue.sejours().stream().map(sejour -> new SejourLigneTempsReponse(sejour.id(), sejour.admisLe(),
                        sejour.jourAdmission(), sejour.sortiLe().orElse(null), sejour.jourSortie().orElse(null))).toList(),
                vue.antibiotiques().stream().map(LigneTempsMappeur::antibiotique).toList(),
                vue.cultures().stream().map(LigneTempsMappeur::culture).toList(),
                vue.analyses().stream().map(LigneTempsMappeur::analyse).toList());
    }

    private static AntibiotiqueLigneTempsReponse antibiotique(LigneTempsVue.AntibiotiqueVue vue) {
        return new AntibiotiqueLigneTempsReponse(libelle(vue.antimicrobien()), vue.voie(), vue.debut(), vue.fin(),
                vue.commenceAvant(), vue.continueApres(), vue.jours().stream().map(jour -> new JourAdministreReponse(jour.jour(),
                jour.nombre(), jour.quantiteTotale(), jour.unite())).toList());
    }

    private static CultureLigneTempsReponse culture(LigneTempsVue.CultureVue vue) {
        return new CultureLigneTempsReponse(vue.resultat(), libelle(vue.specimen()), vue.preleveLe(), vue.jourPrelevement(),
                vue.versions().stream().map(version -> new VersionCultureLigneTempsReponse(version.numero(), version.statut(),
                        version.recuLe(), version.jourReception(), version.organismes().stream().map(LigneTempsMappeur::libelle)
                        .toList())).toList(),
                vue.isolats().stream().map(isolat -> new IsolatLigneTempsReponse(libelle(isolat.organisme()), isolat.statut(),
                        isolat.version(), isolat.sensibilites().stream().map(ligne -> new SensibiliteLigneTempsReponse(
                        libelle(ligne.antimicrobien()), ligne.interpretation())).toList())).toList());
    }

    private static AnalyseLigneTempsReponse analyse(LigneTempsVue.AnalyseVue vue) {
        return new AnalyseLigneTempsReponse(libelle(vue.analyse()), vue.mesures().stream().map(mesure -> new MesureLigneTempsReponse(
                mesure.resultat(), mesure.preleveLe(), mesure.jour(), mesure.valeur(), mesure.nombre(), mesure.unite().orElse(null),
                mesure.statut())).toList());
    }

    private static LibelleLigneTempsReponse libelle(LigneTempsVue.LibelleVue vue) {
        return new LibelleLigneTempsReponse(vue.id().orElse(null), vue.code().orElse(null), vue.abreviation().orElse(null),
                vue.libelles());
    }
}
