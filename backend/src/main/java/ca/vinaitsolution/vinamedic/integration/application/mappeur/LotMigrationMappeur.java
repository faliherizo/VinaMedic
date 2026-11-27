package ca.vinaitsolution.vinamedic.integration.application.mappeur;

import ca.vinaitsolution.vinamedic.integration.application.vue.LotMigrationVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.LotMigration;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.BilanLot;

import java.util.Map;

/** Lot de migration → rapport présenté (ST-10). */
public final class LotMigrationMappeur {

    private LotMigrationMappeur() {
    }

    public static LotMigrationVue vue(LotMigration lot) {
        BilanLot bilan = lot.bilan();
        return new LotMigrationVue(lot.id().valeur(), lot.chargement().connecteur().valeur(), lot.chargement().le(),
                new LotMigrationVue.Volumes(bilan.lus(), bilan.traites(), bilan.sansEffet(), bilan.doublons(), bilan.rejetes()),
                bilan.tauxRejet(), bilan.causes().entrySet().stream().sorted(Map.Entry.comparingByKey()).map(cause -> new LotMigrationVue.CauseVue(cause.getKey(),
                        cause.getValue().nombre(), cause.getValue().echantillons())).toList());
    }
}
