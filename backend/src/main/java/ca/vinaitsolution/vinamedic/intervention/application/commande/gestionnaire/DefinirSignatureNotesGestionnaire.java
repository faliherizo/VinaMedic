package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirSignatureNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.CertificatsEtablissement;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CertificatInvalide;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;

import java.util.Arrays;

/**
 * Choisit qui scelle les notes du tenant (VM-13d, ADR 0061) : une stratégie inconnue est refusée sur son champ ; choisir le cachet de
 * l'établissement sans certificat déclaré pour le tenant est refusé (409) plutôt que de faire échouer chaque signature ensuite. Les
 * notes déjà signées se vérifient toujours sous leur stratégie (R-10). Journalisé comme modification de configuration.
 */
public class DefinirSignatureNotesGestionnaire {

    public static final String STRATEGIE_INCONNUE = "intervention.signature.strategie-inconnue";

    private final ParametresNotesRepository parametres;
    private final CertificatsEtablissement certificats;

    public DefinirSignatureNotesGestionnaire(ParametresNotesRepository parametres, CertificatsEtablissement certificats) {
        this.parametres = parametres;
        this.certificats = certificats;
    }

    @ModificationConfiguration(domaine = "intervention.signature.parametrer")
    public void traiter(DefinirSignatureNotesCommande commande) {
        StrategieSignature strategie = Arrays.stream(StrategieSignature.values()).filter(candidate -> candidate.name()
                .equals(commande.strategie())).findFirst().orElseThrow(() -> ValidationEchouee.surLeChamp("strategieSignature",
                STRATEGIE_INCONNUE));
        if (strategie == StrategieSignature.ETABLISSEMENT && certificats.courant(commande.locataire()).isEmpty()) {
            throw new CertificatInvalide();
        }
        parametres.enregistrer(commande.locataire(), parametres.lire(commande.locataire()).avecSignature(strategie));
    }
}
