import { describe, expect, it } from "vitest";
import { libelleSexe } from "./libelleSexe";

const SEXES = [{ id: "s-f", code: "F", libelles: { "fr-CA": "Féminin", "en-CA": "Female" }, estEnVigueur: true }];

describe("libelleSexe", () => {
  it.each([
    ["s-f", "fr-CA", "F — Féminin"],
    ["s-f", "en-CA", "F — Female"],
    ["s-retire", "fr-CA", "s-retire"],
  ])("sexe %s en %s → %s", (id, langue, attendu) => {
    // Act
    const libelle = libelleSexe(SEXES, id, langue);

    // Assert
    expect(libelle).toBe(attendu);
  });
});
