package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Entité JPA de {@code pharmacie.antimicrobien}, de ses libellés, de ses DDD datées et de ses périodes de surveillance (ADR 0009). */
@Entity
@Table(schema = "pharmacie", name = "antimicrobien")
public class AntimicrobienJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(nullable = false)
    private String abreviation;

    @Column(name = "code_atc", nullable = false)
    private String codeAtc;

    @ElementCollection
    @CollectionTable(schema = "pharmacie", name = "libelle_antimicrobien", joinColumns = @JoinColumn(name = "antimicrobien_id"))
    private List<LibelleAntimicrobienJpa> libelles = new ArrayList<>();

    @ElementCollection
    @CollectionTable(schema = "pharmacie", name = "ddd_reference", joinColumns = @JoinColumn(name = "antimicrobien_id"))
    private List<DddReferenceJpa> ddd = new ArrayList<>();

    @ElementCollection
    @CollectionTable(schema = "pharmacie", name = "periode_surveillance", joinColumns = @JoinColumn(name = "antimicrobien_id"))
    private List<PeriodeSurveillanceJpa> surveillances = new ArrayList<>();

    protected AntimicrobienJpa() {
    }

    public AntimicrobienJpa(Antimicrobien antimicrobien) {
        Antimicrobien.Description description = antimicrobien.description();
        this.id = antimicrobien.id().valeur();
        this.locataireId = antimicrobien.locataire().valeur();
        this.code = antimicrobien.identite().code().valeur();
        this.abreviation = description.abreviation().valeur();
        this.codeAtc = description.codeAtc().valeur();
        this.libelles = new ArrayList<>(description.libelles().parLangue().entrySet().stream()
                .map(libelle -> new LibelleAntimicrobienJpa(locataireId, libelle.getKey(), libelle.getValue())).toList());
        this.ddd = new ArrayList<>(antimicrobien.ddd().stream().map(reference -> new DddReferenceJpa(locataireId, reference))
                .toList());
        this.surveillances = new ArrayList<>(antimicrobien.surveillances().stream()
                .map(periode -> new PeriodeSurveillanceJpa(locataireId, periode)).toList());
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

    public String abreviation() {
        return abreviation;
    }

    public String codeAtc() {
        return codeAtc;
    }

    public List<LibelleAntimicrobienJpa> libelles() {
        return List.copyOf(libelles);
    }

    public List<DddReferenceJpa> ddd() {
        return List.copyOf(ddd);
    }

    public List<PeriodeSurveillanceJpa> surveillances() {
        return List.copyOf(surveillances);
    }
}
