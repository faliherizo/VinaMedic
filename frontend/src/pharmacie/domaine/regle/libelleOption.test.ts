import { describe, expect, it } from "vitest";
import { libelleOption } from "./libelleOption";

const UNITES = [{ code: "G", libelles: { "fr-CA": "g", "en-CA": "g" } }, { code: "MU", libelles: { "fr-CA": "MU" } }];

describe("libelleOption", () => {
  it("rend le libellé de la valeur proposée", () => {
    // Act
    const libelle = libelleOption(UNITES, "G", "en-CA");

    // Assert
    expect(libelle).toBe("g");
  });

  it("rend le code d'une valeur qui n'est plus proposée", () => {
    // Act
    const libelle = libelleOption(UNITES, "UI", "fr-CA");

    // Assert
    expect(libelle).toBe("UI");
  });
});
