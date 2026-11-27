package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.ParametresPharmacieDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmaciePersistanceMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.PharmacieEcritureSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Paramètres de la pharmacie du tenant, écrits sur la version lue (verrou optimiste commun, ADR 0040). */
@Repository
public class ParametresPharmacieRepositoryAdaptateur implements ParametresPharmacieRepository {

    private final ParametresPharmacieDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresPharmacieRepositoryAdaptateur(ParametresPharmacieDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresPharmacie charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(PharmaciePersistanceMappeur::parametres)
                .orElseGet(() -> ParametresPharmacie.initiaux(locataire));
    }

    /**
     * Crée d'abord la ligne vide du tenant (version 0) si elle manque, puis l'écrit sur la version lue ; 0 ligne ⇒ la révision
     * courante est relue et nomme son auteur.
     */
    @Override
    @Transactional
    public void enregistrer(ParametresPharmacie parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        depot.initialiser(parametres.locataire().valeur());
        Revision revision = parametres.revision();
        ParametresPharmacie.Designation designation = parametres.designation();
        int modifiees = entites.createNativeQuery(PharmacieEcritureSql.DESIGNATION)
                .setParameter("voies", designation.voies().map(CatalogueRef::valeur).orElse(null))
                .setParameter("unites", designation.unites().map(CatalogueRef::valeur).orElse(null))
                .setParameter("version", revision.version().numero())
                .setParameter("auteur", revision.auteur().map(Acteur::sujet).orElse(null))
                .setParameter("le", revision.le()).setParameter("locataire", parametres.locataire().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (modifiees == 0) {
            Object[] courante = (Object[]) entites.createNativeQuery(PharmacieEcritureSql.REVISION_PARAMETRES)
                    .setParameter("locataire", parametres.locataire().valeur()).getSingleResult();
            throw PharmaciePersistanceMappeur.revision(courante).concurrente();
        }
    }
}
