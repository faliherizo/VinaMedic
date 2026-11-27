import { describe, expect, it } from "vitest";
import { lireQuantite } from "./quantite";

describe("lireQuantite", () => {
  it.each([["14", 14], ["12,5", 12.5], [" 0.0001 ", 0.0001]])("lit « %s » comme %s", (saisie, attendue) => {
    // Act
    const quantite = lireQuantite(saisie);

    // Assert
    expect(quantite).toBe(attendue);
  });

  it.each(["", "   ", "abc", "1,2,3"])("tient « %s » pour absente", (saisie) => {
    // Act
    const quantite = lireQuantite(saisie);

    // Assert
    expect(quantite).toBeNull();
  });
});
