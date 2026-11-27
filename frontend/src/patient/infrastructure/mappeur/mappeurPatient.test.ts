import { describe, expect, it } from "vitest";
import { versDemandeRecherche, versPatientResume } from "./mappeurPatient";

describe("mappeurPatient", () => {
  it("ramène un état d'identité inconnu à provisoire", () => {
    // Act
    const patient = versPatientResume({ id: "p", nom: "N", prenom: "P", dateNaissance: "2000-01-01", etatIdentite: "INCONNU" });

    // Assert
    expect(patient.etatIdentite).toBe("PROVISOIRE");
  });

  it("omet les critères vides de la demande", () => {
    // Act
    const demande = versDemandeRecherche({ nom: "  ", dateNaissance: "", page: 1 });

    // Assert
    expect(demande).toEqual({ page: 1, taille: 10, tri: "nom" });
  });
});
