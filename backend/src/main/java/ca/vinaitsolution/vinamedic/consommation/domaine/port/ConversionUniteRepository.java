package ca.vinaitsolution.vinamedic.consommation.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;

/** Conversions d'unités du tenant, en ajout seul (écriture ; les lectures passent par {@code ConversionUniteLecture}). */
public interface ConversionUniteRepository {

    /** @throws ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionDejaDefinie si la paire existe déjà, dans un sens ou dans l'autre */
    void ajouter(ConversionUnite conversion);

    /** Une conversion relie-t-elle déjà ces deux unités, dans un sens ou dans l'autre ? */
    boolean existe(LocataireId locataire, CodeUnite une, CodeUnite autre);

    /** Nombre de conversions du tenant (borne du référentiel). */
    long nombre(LocataireId locataire);
}
