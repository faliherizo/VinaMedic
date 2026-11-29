package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Ligne de {@code intervention.entree} : insérée une fois, jamais modifiée (ajout seul, ADR 0051). */
@Entity
@Immutable
@Table(schema = "intervention", name = "entree")
@IdClass(EntreeJpa.Cle.class)
public class EntreeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "intervention_id")
    private UUID interventionId;

    @Id
    @Column(name = "rang")
    private int rang;

    @Column(nullable = false)
    private String nature;

    @Column(nullable = false)
    private LocalDate datee;

    @Column(nullable = false)
    private Instant le;

    @Column(nullable = false)
    private String par;

    @Column(name = "type_code")
    private String typeCode;

    @Column(name = "resultat_code")
    private String resultatCode;

    private String texte;

    private String motif;

    protected EntreeJpa() {
    }

    /** Ligne d'une entrée : clé, nature, jour, écriture, valeurs, motif. */
    public record Ligne(UUID locataireId, UUID interventionId, int rang, String nature, LocalDate datee, Instant le, String par,
                        String typeCode, String resultatCode, String texte, String motif) {
    }

    /** Clé composée (tenant, intervention, rang). */
    public record Cle(UUID locataireId, UUID interventionId, int rang) implements Serializable {

        public Cle() {
            this(null, null, 0);
        }
    }

    public EntreeJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.interventionId = ligne.interventionId();
        this.rang = ligne.rang();
        this.nature = ligne.nature();
        this.datee = ligne.datee();
        this.le = ligne.le();
        this.par = ligne.par();
        this.typeCode = ligne.typeCode();
        this.resultatCode = ligne.resultatCode();
        this.texte = ligne.texte();
        this.motif = ligne.motif();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, interventionId, rang, nature, datee, le, par, typeCode, resultatCode, texte, motif);
    }
}
