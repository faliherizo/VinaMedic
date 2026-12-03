package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.ScellementNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;

/**
 * Aiguillage du scellement (VM-13d, ADR 0061) : une nouvelle signature est scellée selon la stratégie courante du tenant (sceau de la
 * plateforme par défaut, cachet de l'établissement) ; une vérification suit l'algorithme du scellé, jamais la stratégie courante — une
 * note signée sous une stratégie se vérifie sous cette stratégie (R-10).
 */
public final class ScellementParStrategieAdaptateur implements ScellementNotes {

    private final ScellementEd25519Adaptateur plateforme;
    private final ScellementCertificatAdaptateur etablissement;
    private final ParametresNotesRepository parametres;

    public ScellementParStrategieAdaptateur(ScellementEd25519Adaptateur plateforme, ScellementCertificatAdaptateur etablissement,
                                            ParametresNotesRepository parametres) {
        this.plateforme = plateforme;
        this.etablissement = etablissement;
        this.parametres = parametres;
    }

    @Override
    public Scelle sceller(LocataireId locataire, String formeCanonique) {
        return parametres.lire(locataire).signature() == StrategieSignature.ETABLISSEMENT ? etablissement.sceller(locataire, formeCanonique)
                : plateforme.sceller(formeCanonique);
    }

    @Override
    public boolean estIntegre(LocataireId locataire, String formeCanonique, Scelle scelle) {
        return ScellementCertificatAdaptateur.ALGORITHMES.contains(scelle.algorithme())
                ? etablissement.estIntegre(locataire, formeCanonique, scelle) : plateforme.estIntegre(formeCanonique, scelle);
    }
}
