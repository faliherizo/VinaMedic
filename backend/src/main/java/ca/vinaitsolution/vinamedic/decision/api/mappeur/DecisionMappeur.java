package ca.vinaitsolution.vinamedic.decision.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.decision.api.dto.AlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.LieuAlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.MotifAlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.NouvelleRegleDemande;
import ca.vinaitsolution.vinamedic.decision.api.dto.OptionsFiltresAlertesReponse.RegleFiltreAlertesReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.OptionsFiltresAlertesReponse.UniteFiltreAlertesReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.OptionsFiltresAlertesReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.ParametreStrategieReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.PrioriteAlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.RangPrioriteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.RegleAlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.RegleDepistageReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.StrategieDepistageReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.VersionRegleDemande;
import ca.vinaitsolution.vinamedic.decision.api.dto.VersionRegleReponse;
import ca.vinaitsolution.vinamedic.decision.application.commande.RedigerVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteLocaliseeVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.LieuUsagerVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.OptionsFiltresAlertesVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.StrategieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.VersionRegleVue;

/** Vues de {@code decision} → réponses de l'API, demandes → contenu des commandes. */
public final class DecisionMappeur {

    private DecisionMappeur() {
    }

    public static PageReponse<AlerteReponse> alertes(Page<AlerteLocaliseeVue> page) {
        return new PageReponse<>(page.elements().stream().map(DecisionMappeur::alerte).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    /** Alerte et lieu de son usager s'il est connu et dans la portée (VM-27). */
    public static AlerteReponse alerte(AlerteLocaliseeVue localisee) {
        AlerteVue alerte = localisee.alerte();
        return new AlerteReponse(alerte.id(), alerte.patientId(), new RegleAlerteReponse(alerte.regle().id(), alerte.regle().code(),
                alerte.regle().libelles()), alerte.versionRegle(), alerte.strategie(), alerte.nature(),
                new RangPrioriteReponse(alerte.prioriteCode(), alerte.prioriteRang()), alerte.etat(), alerte.estNouvelleDuJour(),
                alerte.reporteeAu().orElse(null), new MotifAlerteReponse(alerte.motifCode(), alerte.motifArguments()),
                alerte.suggestion(), alerte.emiseLe(), alerte.constateLe(), alerte.version(),
                localisee.lieu().map(DecisionMappeur::lieu).orElse(null));
    }

    private static LieuAlerteReponse lieu(LieuUsagerVue lieu) {
        return new LieuAlerteReponse(lieu.installationId(), lieu.installationCode(),
                lieu.unite().map(LieuUsagerVue.Unite::id).orElse(null), lieu.unite().map(LieuUsagerVue.Unite::nom).orElse(null));
    }

    /** Choix des filtres des alertes (VM-26). */
    public static OptionsFiltresAlertesReponse options(OptionsFiltresAlertesVue options) {
        return new OptionsFiltresAlertesReponse(options.unites().stream().map(unite -> new UniteFiltreAlertesReponse(unite.id(),
                unite.nom(), unite.installationId(), unite.installationNom())).toList(),
                options.regles().stream().map(regle -> new RegleFiltreAlertesReponse(regle.code(), regle.libelles())).toList());
    }

    public static PrioriteAlerteReponse priorite(PrioriteVue priorite) {
        return new PrioriteAlerteReponse(priorite.code(), priorite.rang(), priorite.libelles());
    }

    public static StrategieDepistageReponse strategie(StrategieVue strategie) {
        return new StrategieDepistageReponse(strategie.code(), strategie.nature(), strategie.parametres().stream()
                .map(parametre -> new ParametreStrategieReponse(parametre.nom(), parametre.type(), parametre.estObligatoire(),
                        parametre.minimum().orElse(null), parametre.maximum().orElse(null))).toList());
    }

    public static PageReponse<RegleDepistageReponse> regles(Page<RegleVue> page) {
        return new PageReponse<>(page.elements().stream().map(DecisionMappeur::regle).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    public static RegleDepistageReponse regle(RegleVue regle) {
        return new RegleDepistageReponse(regle.id(), regle.code(), regle.libelles(), regle.version(),
                regle.versions().stream().map(DecisionMappeur::version).toList());
    }

    private static VersionRegleReponse version(VersionRegleVue version) {
        return new VersionRegleReponse(version.numero(), version.strategie(), version.parametres(), version.priorite(),
                version.effetDu(), version.suggestion(), version.delaiRearmementJours(), version.estActive(), version.statut(),
                version.redigePar().orElse(null), version.redigeLe(), version.decidePar().orElse(null),
                version.decideLe().orElse(null), version.motifRefus().orElse(null), version.estEnVigueur());
    }

    public static RedigerVersionCommande.Contenu contenu(VersionRegleDemande demande) {
        return new RedigerVersionCommande.Contenu(demande.strategie(), demande.parametres(), demande.priorite(), demande.effetDu(),
                demande.suggestion(), demande.delaiRearmementJours(), demande.estActive());
    }

    public static RedigerVersionCommande.Contenu contenu(NouvelleRegleDemande demande) {
        return new RedigerVersionCommande.Contenu(demande.strategie(), demande.parametres(), demande.priorite(), demande.effetDu(),
                demande.suggestion(), demande.delaiRearmementJours(), demande.estActive());
    }
}
