import { describe, expect, it } from "vitest";
import { dateIso, jourDe, joursDeLaPeriode, moisPrecedentComplet } from "./periode";

describe("periode", () => {
  it.each([
    ["en cours de mois", new Date(2026, 10, 27, 15, 30), { du: "2026-10-01", au: "2026-10-31" }],
    ["en janvier (année précédente)", new Date(2026, 0, 5), { du: "2025-12-01", au: "2025-12-31" }],
    ["en mars d'une année bissextile", new Date(2028, 2, 1), { du: "2028-02-01", au: "2028-02-29" }],
  ])("propose le mois civil complet qui précède la date, %s", (_cas, aujourdhui, attendue) => {
    // Act
    const periode = moisPrecedentComplet(aujourdhui);

    // Assert
    expect(periode).toEqual(attendue);
  });

  it("écrit une date locale au format ISO, mois et jour sur deux chiffres", () => {
    // Act
    const texte = dateIso(new Date(2026, 6, 4));

    // Assert
    expect(texte).toBe("2026-07-04");
  });

  it.each([["2026-02-30"], ["2026-13-01"], ["07/01/2026"], [""], ["2026-7-1"]])("tient « %s » pour une date invalide", (texte) => {
    // Act
    const jour = jourDe(texte);

    // Assert
    expect(jour).toBeNull();
  });

  it("compte les jours d'une période, bornes incluses, année bissextile comprise", () => {
    // Arrange
    const du = jourDe("2028-01-01") ?? 0;
    const au = jourDe("2028-12-31") ?? 0;

    // Act
    const jours = joursDeLaPeriode(du, au);

    // Assert
    expect(jours).toBe(366);
  });
});
