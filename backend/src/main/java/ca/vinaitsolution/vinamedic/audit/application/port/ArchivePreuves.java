package ca.vinaitsolution.vinamedic.audit.application.port;

import ca.vinaitsolution.vinamedic.audit.application.vue.DossierPreuvesVue;

/** Assemble le dossier de preuves en archive : une pièce par fichier et un manifeste d'empreintes. */
public interface ArchivePreuves {

    byte[] assembler(DossierPreuvesVue dossier);
}
