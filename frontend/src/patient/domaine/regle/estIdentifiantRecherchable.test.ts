import { describe, expect, it } from "vitest";
import { estIdentifiantRecherchable } from "./estIdentifiantRecherchable";

describe("estIdentifiantRecherchable", () => {
  it.each([
    ["NAM", "TREJ85041299", true],
    ["", "TREJ85041299", false],
    ["NAM", "   ", false],
    ["NAM", "", false],
  ])("type « %s », valeur « %s » → %s", (codeType, valeur, attendu) => {
    // Act
    const recherchable = estIdentifiantRecherchable({ codeType, valeur });

    // Assert
    expect(recherchable).toBe(attendu);
  });
});
