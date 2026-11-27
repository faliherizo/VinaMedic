import { describe, expect, it } from "vitest";
import { estRechercheValide } from "./estRechercheValide";

describe("estRechercheValide", () => {
  it.each([
    ["Tr", "", true],
    ["T", "", false],
    [" T ", "1985-04-12", false],
    ["", "1985-04-12", true],
    ["", "", false],
  ])("nom « %s », naissance « %s » → %s", (nom, dateNaissance, attendu) => {
    // Act
    const valide = estRechercheValide({ nom, dateNaissance, page: 1 });

    // Assert
    expect(valide).toBe(attendu);
  });
});
