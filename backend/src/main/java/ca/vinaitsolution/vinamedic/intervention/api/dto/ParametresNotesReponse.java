package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Paramètres des notes : type d'identifiant imprimé comme NAM (vide : aucun) ; stratégie de dépôt au dossier et destination du moteur
 * d'interface, pour {@code HL7_MDM} seulement (VM-13c) ; stratégie de signature et certificat de l'établissement déclaré (VM-13d) ;
 * application VinaSign déclarée (VM-13e).
 */
public record ParametresNotesReponse(UUID typeAssuranceMaladie, String strategieDepot, DestinationDepotReponse destinationDepot,
                                     String strategieSignature, CertificatReponse certificatEtablissement,
                                     VinaSignReponse vinaSign) {

    /** Moteur d'interface : hôte, port, TLS. */
    public record DestinationDepotReponse(String hote, int port, boolean estTls) {
    }

    /** Certificat de l'établissement déclaré pour le tenant (VM-13d) : jamais sa clé. */
    public record CertificatReponse(String sujet, String emetteur, Instant valideDu, Instant valideAu, String empreinte) {
    }

    /** Application VinaSign déclarée pour le tenant (VM-13e) : serveur et identifiant client, jamais la clé. */
    public record VinaSignReponse(String serveur, String clientId) {
    }
}
