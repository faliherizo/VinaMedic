package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Colonnes du contexte clinique d'un séjour (ST-16 a) ; toutes facultatives. */
@Embeddable
public record ContexteCliniqueJpa(@Column(name = "medecin_systeme") String medecinSysteme, @Column(name = "medecin_code") String medecinCode,
                                  @Column(name = "medecin_nom") String medecinNom,
                                  @Column(name = "specialite_systeme") String specialiteSysteme,
                                  @Column(name = "specialite_code") String specialiteCode,
                                  @Column(name = "raison_systeme") String raisonSysteme, @Column(name = "raison_code") String raisonCode,
                                  @Column(name = "diagnostic_code") String diagnosticCode,
                                  @Column(name = "diagnostic_libelle") String diagnosticLibelle,
                                  @Column(name = "diagnostic_systeme") String diagnosticSysteme) {

    @Override
    public String toString() {
        return "ContexteCliniqueJpa[***]";
    }
}
