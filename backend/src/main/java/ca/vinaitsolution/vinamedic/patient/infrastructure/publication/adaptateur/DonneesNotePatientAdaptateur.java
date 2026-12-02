package ca.vinaitsolution.vinamedic.patient.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.application.port.DonneesNotePatient;
import ca.vinaitsolution.vinamedic.patient.application.validator.SexeValidator;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesNoteVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql.DonneesDeclarationSql;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql.DonneesNoteSql;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Données d'un usager pour l'impression d'une note (VM-13) : identifiants déchiffrés à la demande, jamais journalisés. */
@Component
public class DonneesNotePatientAdaptateur implements DonneesNotePatient {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final ChiffrementIdentifiants chiffrement;
    private final DonneesDeclarationPatientAdaptateur.Referentiel referentiel;

    public DonneesNotePatientAdaptateur(JdbcClient jdbc, PorteeLocataire portee, ChiffrementIdentifiants chiffrement,
                                        DonneesDeclarationPatientAdaptateur.Referentiel referentiel) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.chiffrement = chiffrement;
        this.referentiel = referentiel;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DonneesNoteVue> donnees(LocataireId locataire, String patientId, Optional<String> installation,
                                            Optional<String> typeAssuranceMaladie) {
        portee.appliquer(locataire);
        UUID patient = UUID.fromString(patientId);
        return jdbc.sql(DonneesNoteSql.PATIENT).param("locataire", locataire.valeur()).param("patient", patient)
                .query((ligne, rang) -> new Fiche(ligne.getString("nom"), ligne.getString("prenom"),
                        ligne.getObject("date_naissance", LocalDate.class), Optional.ofNullable(ligne.getObject("sexe_id", UUID.class))))
                .optional()
                .map(fiche -> new DonneesNoteVue(fiche.nom(), fiche.prenom(), fiche.naissance(),
                        fiche.sexe().flatMap(sexe -> libelles(locataire, sexe)).orElse(Map.of()),
                        installation.flatMap(lieu -> identifiant(locataire, new Cible(DonneesDeclarationSql.DOSSIER, "installation", lieu),
                                patient)),
                        typeAssuranceMaladie.flatMap(type -> identifiant(locataire, new Cible(DonneesNoteSql.PAR_TYPE, "type", type),
                                patient))));
    }

    /** Identité et valeur de sexe de l'usager. */
    private record Fiche(String nom, String prenom, LocalDate naissance, Optional<UUID> sexe) {

        @Override
        public String toString() {
            return "Fiche[***]";
        }
    }

    /** Requête d'un identifiant et son critère (installation du dossier ou type du NAM). */
    private record Cible(String sql, String parametre, String valeur) {
    }

    private Optional<String> identifiant(LocataireId locataire, Cible cible, UUID patient) {
        return jdbc.sql(cible.sql()).param("locataire", locataire.valeur()).param("patient", patient)
                .param(cible.parametre(), UUID.fromString(cible.valeur()))
                .query((ligne, rang) -> chiffrement.dechiffrer(locataire, new TypeIdentifiantRef(ligne.getObject("type_identifiant_id", UUID.class)),
                        new ValeurChiffree(Base64.getEncoder().encodeToString(ligne.getBytes("valeur_chiffree"))))).optional();
    }

    private Optional<Map<String, String>> libelles(LocataireId locataire, UUID sexe) {
        return referentiel.designations().designe(locataire, SexeValidator.ROLE_SEXE)
                .flatMap(catalogue -> referentiel.valeurs().valeurs(locataire, catalogue.toString()).stream()
                        .filter(valeur -> valeur.id().equals(sexe)).map(ValeurCatalogueVue::libelles).findFirst());
    }
}
