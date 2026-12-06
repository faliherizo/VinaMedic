package ca.vinaitsolution.vinamedic.identite.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.identite.api.dto.CorrespondanceGroupeReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.EntreeJournalAccesReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.ParametresAnnuaireReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.PlageReseauReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.VerificationJournalAccesReponse;
import ca.vinaitsolution.vinamedic.identite.application.vue.CorrespondanceGroupeVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.ParametresAnnuaireVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.PlageReseauVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.VerificationJournalAccesVue;

import java.util.Optional;
import java.util.function.Function;

/** Vues de l'annuaire, des plages internes et du journal des accès → réponses HTTP. */
public final class AnnuaireMappeur {

    private AnnuaireMappeur() {
    }

    public static ParametresAnnuaireReponse parametres(ParametresAnnuaireVue vue) {
        ParametresAnnuaireVue.Champs champs = vue.champs().orElse(new ParametresAnnuaireVue.Champs(null, null, null, null, null, null));
        return new ParametresAnnuaireReponse(vue.estActif(), champs.url(), champs.baseRecherche(), champs.attributIdentifiant(),
                champs.baseGroupes(), champs.compteService(), champs.certificatAutorite(), vue.secretServiceConfigure(), vue.version());
    }

    public static PageReponse<CorrespondanceGroupeReponse> correspondances(Page<CorrespondanceGroupeVue> page) {
        return pagine(page, vue -> new CorrespondanceGroupeReponse(vue.id(), vue.groupe(), vue.roleId()));
    }

    public static PageReponse<PlageReseauReponse> plages(Page<PlageReseauVue> page) {
        return pagine(page, vue -> new PlageReseauReponse(vue.id(), vue.plage(), vue.libelle()));
    }

    public static PageReponse<EntreeJournalAccesReponse> journal(Page<EntreeJournalAccesVue> page) {
        return pagine(page, AnnuaireMappeur::entree);
    }

    public static VerificationJournalAccesReponse verification(VerificationJournalAccesVue vue) {
        return new VerificationJournalAccesReponse(vue.estIntegre(), vue.maillons(), vue.premierRangAltere().orElse(null));
    }

    private static EntreeJournalAccesReponse entree(EntreeJournalAccesVue vue) {
        EntreeJournalAccesVue.Contenu contenu = vue.contenu();
        Optional<EntreeJournalAccesVue.Chainage> chainage = vue.chainage();
        return new EntreeJournalAccesReponse(chainage.map(EntreeJournalAccesVue.Chainage::rang).orElse(null), vue.horodatage(),
                contenu.nature(), contenu.sujet(), contenu.methode(), contenu.origine(), contenu.detail(),
                chainage.map(EntreeJournalAccesVue.Chainage::precedente).orElse(null),
                chainage.map(EntreeJournalAccesVue.Chainage::empreinte).orElse(null));
    }

    private static <V, R> PageReponse<R> pagine(Page<V> page, Function<V, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }
}
