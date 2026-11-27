package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.doublure.AnnuaireAuteursContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Contrat de l'annuaire des auteurs contre Spring Data JPA, PostgreSQL réel et la RLS du rôle applicatif (ADR 0040). */
class AnnuaireAuteursAdaptateurTest extends IntegrationPostgres implements AnnuaireAuteursContrat {

    @Autowired
    private AnnuaireAuteurs annuaire;

    @Override
    public AnnuaireAuteurs annuaire() {
        return annuaire;
    }

    /** Hors RLS, par le propriétaire : seul l'adaptateur éprouvé passe par le rôle applicatif. */
    @Override
    public void inscrire(LocataireId locataire, String sujet, String nomAffiche) {
        proprietaire().sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) "
                        + "VALUES (:locataire, :id, :sujet, :nom, true)")
                .param("locataire", locataire.valeur()).param("id", UUID.randomUUID()).param("sujet", sujet)
                .param("nom", nomAffiche).update();
    }
}
