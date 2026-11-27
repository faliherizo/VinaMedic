package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code pharmacie.antimicrobien} : description et révision (version, auteur, instant ; ADR 0040). Les mises à jour
 * sont des écritures conditionnelles sur la version lue, faites par l'adaptateur : l'entité n'est qu'insérée et lue. L'historique
 * (DDD, périodes) a ses propres entités, en ajout seul.
 */
@Entity
@Table(schema = "pharmacie", name = "antimicrobien")
public class AntimicrobienJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(name = "libelle_fr", nullable = false, updatable = false)
    private String libelleFr;

    @Column(name = "libelle_en", updatable = false)
    private String libelleEn;

    @Column(nullable = false, updatable = false)
    private String abreviation;

    @Column(name = "code_atc", nullable = false, updatable = false)
    private String codeAtc;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false, updatable = false)
    private Instant modifieLe;

    protected AntimicrobienJpa() {
    }

    public AntimicrobienJpa(Antimicrobien antimicrobien) {
        Antimicrobien.Description description = antimicrobien.description();
        this.id = antimicrobien.id().valeur();
        this.locataireId = antimicrobien.locataire().valeur();
        this.code = antimicrobien.identite().code().valeur();
        this.libelleFr = description.libelles().francais();
        this.libelleEn = description.libelles().anglais().orElse(null);
        this.abreviation = description.abreviation().valeur();
        this.codeAtc = description.codeAtc().valeur();
        this.version = antimicrobien.revision().version().numero();
        this.modifiePar = antimicrobien.revision().auteur().map(Acteur::sujet).orElse(null);
        this.modifieLe = antimicrobien.revision().le();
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

    public String libelleFr() {
        return libelleFr;
    }

    public String libelleEn() {
        return libelleEn;
    }

    public String abreviation() {
        return abreviation;
    }

    public String codeAtc() {
        return codeAtc;
    }

    public long version() {
        return version;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
