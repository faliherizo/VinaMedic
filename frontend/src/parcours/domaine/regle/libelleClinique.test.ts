import { describe, expect, it } from "vitest";
import { libelleClinique } from "./libelleClinique";

describe("libelleClinique", () => {
  it.each([
    [{ code: "MED", libelles: { "fr-CA": "Médecine", "en-CA": "Medicine" } }, "en-CA", "Medicine"],
    [{ code: "MED", libelles: { "fr-CA": "Médecine" } }, "en-CA", "Médecine"],
    [{ code: "CHIR", libelles: {} }, "fr-CA", null],
  ])("%o en %s → %s", (code, langue, attendu) => {
    // Act
    const libelle = libelleClinique(code, langue);

    // Assert
    expect(libelle).toBe(attendu);
  });
});
