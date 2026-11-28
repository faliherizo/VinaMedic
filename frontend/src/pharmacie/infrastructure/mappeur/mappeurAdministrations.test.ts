import { describe, expect, it } from "vitest";
import { versAdministration } from "./mappeurAdministrations";

const DTO = {
  id: "ad-1", antimicrobienId: "a-1", antimicrobienCode: "VANCO", abreviation: "VAN", libelles: { "fr-CA": "Vancomycine" },
  quantite: 1, unite: "G", voie: "IV", administreeLe: "2026-11-27T08:00:00", jour: "2026-11-27", identifiantSource: "EXE-1-1",
  etat: "ANNULEE", recueLe: "2026-11-27T15:15:00Z",
} as const;

describe("mappeurAdministrations", () => {
  it("traduit une fréquence omise par null", () => {
    // Act
    const administration = versAdministration(DTO);

    // Assert
    expect(administration.frequence).toBeNull();
    expect(administration.etat).toBe("ANNULEE");
  });

  it("traduit une fréquence nulle par null", () => {
    // Act
    const administration = versAdministration({ ...DTO, frequence: null });

    // Assert
    expect(administration.frequence).toBeNull();
  });

  it("n'expose pas les données de traçabilité de la source", () => {
    // Act
    const administration = versAdministration({ ...DTO, frequence: "BID", ordonnanceSource: "ORD-1", sejourId: "s-1" });

    // Assert
    expect(Object.keys(administration).sort()).toEqual(["abreviation", "administreeLe", "antimicrobienCode", "etat", "frequence", "id",
      "jour", "libelles", "quantite", "unite", "voie"]);
    expect(administration.frequence).toBe("BID");
  });
});
