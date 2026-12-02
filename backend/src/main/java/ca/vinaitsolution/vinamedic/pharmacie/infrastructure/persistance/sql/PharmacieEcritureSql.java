package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql;

/**
 * Écritures conditionnelles sur la version lue (verrou optimiste, ADR 0040) : 0 ligne modifiée ⇒ version dépassée (ou ressource
 * absente), et l'adaptateur relit la révision courante pour nommer son auteur.
 */
public final class PharmacieEcritureSql {

    /** Nouvelle description et révision d'un antimicrobien ; le code n'est jamais modifié. */
    public static final String DESCRIPTION = "UPDATE pharmacie.antimicrobien SET libelle_fr = :libelleFr, libelle_en = :libelleEn, "
            + "abreviation = :abreviation, code_atc = :codeAtc, version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Révision seule (ajout à l'historique) : verrouille la ligne de l'antimicrobien jusqu'à la fin de la transaction. */
    public static final String REVISION = "UPDATE pharmacie.antimicrobien SET version = :version, modifie_par = :auteur, "
            + "modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    /** Révision courante d'un antimicrobien (instant en millisecondes), relue sans passer par le contexte de persistance. */
    public static final String REVISION_COURANTE = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM pharmacie.antimicrobien WHERE locataire_id = :locataire AND id = :id";

    /** Entrée du journal des reprises (ADR 0057) ; identifiant et transaction posés par la base. */
    public static final String REPRISE = "INSERT INTO pharmacie.reprise_referentiel (locataire_id, antimicrobien_id, nature, voie, "
            + "date_effet, quantite_avant, unite_avant, quantite_apres, unite_apres, fin_avant, motif, auteur, le) VALUES (:locataire, "
            + ":id, :nature, :voie, :date, :quantiteAvant, :uniteAvant, :quantiteApres, :uniteApres, :finAvant, :motif, :auteur, :le)";

    /** DDD future annulée : permise par le déclencheur grâce à l'entrée de la même transaction. */
    public static final String ANNULATION_DDD = "DELETE FROM pharmacie.ddd_reference WHERE locataire_id = :locataire "
            + "AND antimicrobien_id = :id AND voie = :voie AND effet_du = :date";

    /** DDD en vigueur corrigée : mêmes conditions. */
    public static final String CORRECTION_DDD = "UPDATE pharmacie.ddd_reference SET quantite = :quantite, unite = :unite "
            + "WHERE locataire_id = :locataire AND antimicrobien_id = :id AND voie = :voie AND effet_du = :date";

    /** Retrait programmé annulé : la période redevient en cours. */
    public static final String ANNULATION_RETRAIT = "UPDATE pharmacie.periode_surveillance SET fin = NULL WHERE locataire_id = "
            + ":locataire AND antimicrobien_id = :id AND debut = :date AND fin = :finAvant";

    /** Nouvelle désignation et révision des paramètres. */
    public static final String DESIGNATION = "UPDATE pharmacie.parametres SET catalogue_voies_id = :voies, "
            + "catalogue_unites_id = :unites, version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND version = :versionLue";

    /** Révision courante des paramètres. */
    public static final String REVISION_PARAMETRES = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM pharmacie.parametres WHERE locataire_id = :locataire";

    private PharmacieEcritureSql() {
    }
}
