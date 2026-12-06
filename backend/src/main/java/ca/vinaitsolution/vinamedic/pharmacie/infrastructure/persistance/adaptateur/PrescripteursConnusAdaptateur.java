package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.PrescripteursConnus;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.PrescripteursSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Port publié à {@code rapport}, lu en SQL comme son voisin {@link AdministrationsAntimicrobiensAdaptateur} (lecture d'agrégation,
 * sans agrégat à reconstituer) ; index partiel {@code administration_prescripteur_ix}.
 */
@Repository
public class PrescripteursConnusAdaptateur implements PrescripteursConnus {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PrescripteursConnusAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrescripteurVue> prescripteurs(LocataireId locataire, int limite) {
        portee.appliquer(locataire);
        return jdbc.sql(PrescripteursSql.PRESCRIPTEURS).param("locataire", locataire.valeur()).param("limite", limite)
                .query((ligne, rang) -> new PrescripteurVue(ligne.getString("prescripteur_source"),
                        Optional.ofNullable(ligne.getString("prescripteur_nom"))))
                .list();
    }
}
