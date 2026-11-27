package ca.vinaitsolution.vinamedic.integration.domaine.port;

import ca.vinaitsolution.vinamedic.integration.domaine.entite.LotMigration;

/** Rapports des lots de migration du tenant (ST-10). */
public interface LotMigrationRepository {

    void ajouter(LotMigration lot);
}
