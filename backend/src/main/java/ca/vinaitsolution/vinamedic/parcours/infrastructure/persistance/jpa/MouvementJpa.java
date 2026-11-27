package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDateTime;
import java.util.UUID;

/** Ligne de {@code parcours.mouvement} ; {@code locataire_id} porté explicitement (clé composite, RLS). */
@Embeddable
public class MouvementJpa {

    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;

    @Column(name = "unite_id", nullable = false)
    private UUID uniteId;

    @Column(nullable = false)
    private LocalDateTime debut;

    @Column(nullable = false)
    private String nature;

    @Column(name = "annule_le")
    private LocalDateTime annuleLe;

    protected MouvementJpa() {
    }

    public MouvementJpa(UUID locataireId, Mouvement mouvement) {
        this.locataireId = locataireId;
        this.uniteId = mouvement.unite().valeur();
        this.debut = mouvement.debut();
        this.nature = mouvement.nature().name();
        this.annuleLe = mouvement.annuleLe().orElse(null);
    }

    public UUID uniteId() {
        return uniteId;
    }

    public LocalDateTime debut() {
        return debut;
    }

    public String nature() {
        return nature;
    }

    public LocalDateTime annuleLe() {
        return annuleLe;
    }
}
