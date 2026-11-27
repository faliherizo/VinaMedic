package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

/**
 * Entité JPA de {@code pharmacie.antimicrobien} : description et version (verrou optimiste, ADR 0041). L'historique (DDD,
 * périodes) a ses propres entités, en ajout seul : aucune collection ici, donc aucune réécriture des lignes filles.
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

    @Column(name = "libelle_fr", nullable = false)
    private String libelleFr;

    @Column(name = "libelle_en")
    private String libelleEn;

    @Column(nullable = false)
    private String abreviation;

    @Column(name = "code_atc", nullable = false)
    private String codeAtc;

    @Version
    @Column(nullable = false)
    private long version;

    protected AntimicrobienJpa() {
    }

    public AntimicrobienJpa(Antimicrobien antimicrobien) {
        this.id = antimicrobien.id().valeur();
        this.locataireId = antimicrobien.locataire().valeur();
        this.code = antimicrobien.identite().code().valeur();
        decrire(antimicrobien.description());
    }

    /** Nouvelle description ; la version avance à la mise à jour, sous condition de la version lue. */
    public final void decrire(Antimicrobien.Description description) {
        this.libelleFr = description.libelles().francais();
        this.libelleEn = description.libelles().anglais().orElse(null);
        this.abreviation = description.abreviation().valeur();
        this.codeAtc = description.codeAtc().valeur();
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
}
