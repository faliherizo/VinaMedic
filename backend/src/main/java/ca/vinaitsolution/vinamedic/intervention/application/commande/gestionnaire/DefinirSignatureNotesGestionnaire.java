package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirSignatureNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.DisponibiliteSignature;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;

import java.util.Arrays;

/**
 * Choisit qui scelle les notes du tenant (VM-13d, ADR 0061 ; VM-13e, ADR 0062) : une stratégie inconnue est refusée sur son champ ;
 * une stratégie inutilisable par le tenant (certificat de l'établissement ou application VinaSign non déclarés) est refusée (409)
 * plutôt que de faire échouer chaque signature ensuite. Les notes déjà signées se vérifient toujours sous leur stratégie (R-10).
 * Journalisé comme modification de configuration.
 */
public class DefinirSignatureNotesGestionnaire {

    public static final String STRATEGIE_INCONNUE = "intervention.signature.strategie-inconnue";

    private final ParametresNotesRepository parametres;
    private final DisponibiliteSignature disponibilite;

    public DefinirSignatureNotesGestionnaire(ParametresNotesRepository parametres, DisponibiliteSignature disponibilite) {
        this.parametres = parametres;
        this.disponibilite = disponibilite;
    }

    @ModificationConfiguration(domaine = "intervention.signature.parametrer")
    public void traiter(DefinirSignatureNotesCommande commande) {
        StrategieSignature strategie = Arrays.stream(StrategieSignature.values()).filter(candidate -> candidate.name()
                .equals(commande.strategie())).findFirst().orElseThrow(() -> ValidationEchouee.surLeChamp("strategieSignature",
                STRATEGIE_INCONNUE));
        disponibilite.exigerDisponible(commande.locataire(), strategie);
        parametres.enregistrer(commande.locataire(), parametres.lire(commande.locataire()).avecSignature(strategie));
    }
}
