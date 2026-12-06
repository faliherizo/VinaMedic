package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Tête de la chaîne du journal des accès d'un tenant (EF-34, VM-21) : verrouillée le temps d'une écriture. */
@Entity
@Table(schema = "identite", name = "tete_journal_acces")
public class TeteJournalAccesJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(nullable = false)
    private long rang;

    @Column(nullable = false)
    private String empreinte;

    /** Horodatage du dernier maillon ; nul pour une tête vide. */
    @Column
    private Instant horodatage;

    protected TeteJournalAccesJpa() {
    }

    public long rang() {
        return rang;
    }

    public String empreinte() {
        return empreinte;
    }

    public Optional<Instant> horodatage() {
        return Optional.ofNullable(horodatage);
    }

    /** Avance la tête sur le dernier maillon écrit. */
    public void avancer(long nouveauRang, String nouvelleEmpreinte, Instant nouvelHorodatage) {
        rang = nouveauRang;
        empreinte = nouvelleEmpreinte;
        horodatage = nouvelHorodatage;
    }
}
