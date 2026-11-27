package ca.vinaitsolution.vinamedic.retention.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.retention.application.port.Archivage;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Archivage simulé : volumes fixés par le test, chaque demande retenue (opération, catégorie, date limite, lot). */
public final class ArchivageMemoire implements Archivage {

    private final List<String> demandes = new ArrayList<>();
    private int archivees;
    private int disposees;

    public void rendre(int archives, int disposes) {
        archivees = archives;
        disposees = disposes;
    }

    public List<String> demandes() {
        return List.copyOf(demandes);
    }

    @Override
    public int archiver(LocataireId locataire, String categorie, Instant avant, int limite) {
        demandes.add("archiver " + categorie + "<" + avant + "#" + limite);
        return archivees;
    }

    @Override
    public int disposer(LocataireId locataire, String categorie, Instant avant, int limite) {
        demandes.add("disposer " + categorie + "<" + avant + "#" + limite);
        int rendus = disposees;
        disposees = Math.max(0, disposees - limite);
        return Math.min(rendus, limite);
    }
}
