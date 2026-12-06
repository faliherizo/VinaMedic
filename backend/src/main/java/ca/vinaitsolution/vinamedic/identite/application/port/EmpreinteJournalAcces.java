package ca.vinaitsolution.vinamedic.identite.application.port;

/** Fonction d'empreinte de la chaîne du journal des accès (EF-34, VM-21) : SHA-256 hexadécimal en infrastructure. */
public interface EmpreinteJournalAcces {

    String empreinte(String texte);
}
