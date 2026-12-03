package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Dépôt d'une note (VM-13c) : identité insérée une fois, suivi mis à jour sous verrou de ligne. */
@Entity
@Table(schema = "intervention", name = "depot_note")
@IdClass(DepotNoteJpa.Cle.class)
public class DepotNoteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "note_id", nullable = false, updatable = false)
    private UUID noteId;

    @Column(name = "version_deposee", nullable = false, updatable = false)
    private int versionDeposee;

    @Column(name = "version_remplacee", updatable = false)
    private Integer versionRemplacee;

    @Column(nullable = false, updatable = false)
    private String strategie;

    @Column(nullable = false)
    private String statut;

    private int tentatives;

    private String motif;

    private String controle;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe;

    @Column(name = "traite_le")
    private Instant traiteLe;

    protected DepotNoteJpa() {
    }

    /** Ce qui identifie le dépôt : clé, note, versions, stratégie, création. */
    public record Identite(UUID locataireId, UUID id, UUID noteId, int versionDeposee, Integer versionRemplacee, String strategie,
                           Instant creeLe) {
    }

    /** Ce qui suit le dépôt : statut, tentatives, motif, accusé, dernier traitement. */
    public record Suivi(String statut, int tentatives, String motif, String controle, Instant traiteLe) {
    }

    public DepotNoteJpa(Identite identite, Suivi suivi) {
        this.locataireId = identite.locataireId();
        this.id = identite.id();
        this.noteId = identite.noteId();
        this.versionDeposee = identite.versionDeposee();
        this.versionRemplacee = identite.versionRemplacee();
        this.strategie = identite.strategie();
        this.creeLe = identite.creeLe();
        suivre(suivi);
    }

    public final void suivre(Suivi suivi) {
        this.statut = suivi.statut();
        this.tentatives = suivi.tentatives();
        this.motif = suivi.motif();
        this.controle = suivi.controle();
        this.traiteLe = suivi.traiteLe();
    }

    public Identite identite() {
        return new Identite(locataireId, id, noteId, versionDeposee, versionRemplacee, strategie, creeLe);
    }

    public Suivi suivi() {
        return new Suivi(statut, tentatives, motif, controle, traiteLe);
    }

    /** Clé composée (tenant, identifiant). */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }
}
