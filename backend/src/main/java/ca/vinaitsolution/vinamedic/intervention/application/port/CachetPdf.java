package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/**
 * Cachet du PDF d'une version signée (VM-13d, ADR 0061) : sous la stratégie {@code ETABLISSEMENT}, une signature PAdES par le
 * certificat de l'établissement, vérifiable par tout lecteur PDF ; sinon, le PDF tel quel.
 */
public interface CachetPdf {

    byte[] apposer(LocataireId locataire, byte[] pdf);
}
