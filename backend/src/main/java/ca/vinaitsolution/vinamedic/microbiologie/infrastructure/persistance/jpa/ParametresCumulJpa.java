package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Version des paramètres de l'antibiogramme cumulé ({@code microbiologie.parametres_cumul}) : insérée une fois (ADR 0046). */
@Entity
@Immutable
@Table(schema = "microbiologie", name = "parametres_cumul")
@IdClass(ParametresCumulJpa.Cle.class)
public class ParametresCumulJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "numero")
    private long numero;

    @Column(name = "seuil_minimal", nullable = false)
    private int seuilMinimal;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "specimens_depistage", nullable = false)
    private UUID[] specimensDepistage;

    @Column(name = "auteur", nullable = false)
    private String auteur;

    @Column(name = "enregistre_le", nullable = false)
    private Instant enregistreLe;

    /** Clé composée (tenant, numéro). */
    public record Cle(UUID locataireId, long numero) implements Serializable {
    }

    protected ParametresCumulJpa() {
    }

    /** Ligne d'une version : tenant et numéro, seuil, spécimens de dépistage, auteur et instant. */
    public record Ligne(UUID locataireId, long numero, int seuilMinimal, List<UUID> specimensDepistage, String auteur,
                        Instant enregistreLe) {
    }

    public ParametresCumulJpa(Ligne ligne) {
        this.locataireId = ligne.locataireId();
        this.numero = ligne.numero();
        this.seuilMinimal = ligne.seuilMinimal();
        this.specimensDepistage = ligne.specimensDepistage().toArray(UUID[]::new);
        this.auteur = ligne.auteur();
        this.enregistreLe = ligne.enregistreLe();
    }

    public Ligne ligne() {
        return new Ligne(locataireId, numero, seuilMinimal, List.of(specimensDepistage), auteur, enregistreLe);
    }
}
