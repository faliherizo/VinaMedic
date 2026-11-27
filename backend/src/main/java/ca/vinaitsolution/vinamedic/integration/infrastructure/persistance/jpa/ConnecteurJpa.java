package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ParametresConnecteur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code integration.connecteur} (ADR 0009). */
@Entity
@Table(schema = "integration", name = "connecteur")
public class ConnecteurJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(nullable = false, updatable = false)
    private String nom;

    @Column(name = "systeme_source", nullable = false, updatable = false)
    private String systemeSource;

    @Column(name = "installation_id", nullable = false, updatable = false)
    private UUID installationId;

    @Column(name = "type_dossier", nullable = false, updatable = false)
    private String typeDossier;

    @Column(name = "type_provincial", updatable = false)
    private String typeProvincial;

    @Column(nullable = false)
    private boolean actif;

    protected ConnecteurJpa() {
    }

    public ConnecteurJpa(Connecteur connecteur) {
        ParametresConnecteur parametres = connecteur.parametres();
        this.id = connecteur.id().valeur();
        this.locataireId = connecteur.locataire().valeur();
        this.code = connecteur.definition().code().valeur();
        this.nom = connecteur.definition().nom().valeur();
        this.systemeSource = parametres.systemeSource();
        this.installationId = parametres.installation();
        this.typeDossier = parametres.typeDossier();
        this.typeProvincial = parametres.typeProvincial().orElse(null);
        this.actif = connecteur.estActif();
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String code() {
        return code;
    }

    public String nom() {
        return nom;
    }

    public String systemeSource() {
        return systemeSource;
    }

    public UUID installationId() {
        return installationId;
    }

    public String typeDossier() {
        return typeDossier;
    }

    public String typeProvincial() {
        return typeProvincial;
    }

    public boolean estActif() {
        return actif;
    }
}
