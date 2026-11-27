package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.vue.AccuseVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AccuseHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.IssueReception;

/**
 * Réception par un transport sans jeton (ST-15, ADR 0030) : le tenant et le connecteur viennent de la configuration de l'écouteur, jamais
 * du message ; le tenant doit être inscrit et actif et le module {@code integration} actif pour lui. La réception elle-même est celle de
 * ST-01 ({@link RecevoirMessageGestionnaire}, inchangée) ; son issue devient un accusé HL7 en mode original. Ne connaît ni socket ni MLLP.
 */
public class ReceptionTransportGestionnaire {

    public static final String MODULE = "integration";
    public static final String LOCATAIRE_INACTIF = "integration.locataire.inactif";
    public static final String MODULE_INACTIF = "integration.module.inactif";
    public static final String ERREUR_TECHNIQUE = "integration.erreur-technique";
    public static final String TROP_VOLUMINEUX = "integration.message.trop-volumineux";
    static final int LONGUEUR_CONTROLE = 20;

    private final RecevoirMessageGestionnaire reception;
    private final Controles controles;
    private final Outils outils;

    public ReceptionTransportGestionnaire(RecevoirMessageGestionnaire reception, Controles controles, Outils outils) {
        this.reception = reception;
        this.controles = controles;
        this.outils = outils;
    }

    public AccuseVue traiter(RecevoirMessageCommande commande) {
        return accuser(commande.contenu(), issue(commande));
    }

    /** Rejet décidé par le transport (trame trop volumineuse, erreur technique) : accusé AR, rien n'est journalisé ni appliqué. */
    public AccuseVue rejeter(String contenu, String motif) {
        return accuser(contenu, new IssueReception.Rejetee(motif));
    }

    private IssueReception issue(RecevoirMessageCommande commande) {
        if (!controles.registre().estActif(commande.locataire())) {
            return new IssueReception.Rejetee(LOCATAIRE_INACTIF);
        }
        if (controles.modules().modulesInactifs(commande.locataire()).contains(MODULE)) {
            return new IssueReception.Rejetee(MODULE_INACTIF);
        }
        try {
            ReceptionVue vue = reception.traiter(commande);
            return vue.motif().<IssueReception>map(IssueReception.EnErreur::new).orElseGet(IssueReception.Acceptee::new);
        } catch (ExceptionMetier refus) {
            return new IssueReception.Rejetee(RecevoirMessageGestionnaire.motif(refus));
        }
    }

    /** MSH-10 de l'accusé : 20 caractères au plus (HL7 v2.3 à 2.5), tirés d'un identifiant non prédictible. */
    private AccuseVue accuser(String contenu, IssueReception issue) {
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(contenu);
        String controle = outils.generateur().nouveau().toString().replace("-", "").substring(0, LONGUEUR_CONTROLE);
        String accuse = AccuseHl7.accuse(recu, issue, new AccuseHl7.Emission(controle, outils.horloge().maintenant()));
        return new AccuseVue(issue.code().name(), issue.motif(), recu.controle(), accuse);
    }

    /** Contrôles du tenant faits à chaque message (aucun jeton ne les a faits). */
    public record Controles(RegistreLocataires registre, ModulesInactifs modules) {
    }

    /** Horloge et identifiants injectés. */
    public record Outils(Horloge horloge, GenerateurIdentifiant generateur) {
    }
}
