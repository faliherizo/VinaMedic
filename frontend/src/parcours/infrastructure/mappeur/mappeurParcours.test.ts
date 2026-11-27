import { describe, expect, it } from "vitest";
import { versClinique } from "./mappeurParcours";

describe("versClinique", () => {
  it("lit le contexte clinique transmis, diagnostic sans son système de codage", () => {
    // Act
    const clinique = versClinique({ medecinTraitant: { code: "M1", nom: "Dupont" }, specialite: { code: "MED", libelles: { "fr-CA": "Médecine" } },
      raisonAdmission: null, diagnostic: { code: "A41.9", libelle: "Sepsis", systeme: "I10C" } });

    // Assert
    expect(clinique).toEqual({ medecin: { code: "M1", nom: "Dupont" }, specialite: { code: "MED", libelles: { "fr-CA": "Médecine" } },
      raison: null, diagnostic: { code: "A41.9", libelle: "Sepsis" } });
  });

  it.each([[null], [undefined], [{}]])("rend un contexte vide pour %o", (dto) => {
    // Act
    const clinique = versClinique(dto);

    // Assert
    expect(clinique).toEqual({ medecin: null, specialite: null, raison: null, diagnostic: null });
  });
});
