package ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;

import java.util.Optional;

/**
 * Qui produit le CMS détaché d'un PDF signé sous une stratégie (VM-13e, ADR 0062) : certificat de l'établissement, cachet VinaSign.
 * Inscrit au registre {@code CachetPdfAdaptateur} ; une stratégie sans signataire rend le PDF tel quel.
 */
public interface SignataireCmsPdf {

    StrategieSignature strategie();

    /** Signataire utilisable par le tenant maintenant ; vide : le PDF est rendu tel quel (aucun certificat valide, aucune application). */
    Optional<Signataire> pour(LocataireId locataire);

    /** Nom inscrit au dictionnaire de signature et CMS détaché (DER) du contenu couvert par la plage {@code ByteRange}. */
    record Signataire(String nom, CmsDetache cms) {
    }

    /** CMS détaché du contenu ; une panne d'un service distant est une exception non contrôlée (503). */
    @FunctionalInterface
    interface CmsDetache {

        byte[] signer(byte[] contenu);
    }
}
