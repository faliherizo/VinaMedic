import { describe, expect, it } from "vitest";
import { textesDeListe } from "./textesDeListe";

describe("textesDeListe", () => {
  it.each([
    [["Ouvrir", "Choisir"], ["Ouvrir", "Choisir"]],
    [["Ouvrir", 3, null], ["Ouvrir"]],
    ["aide.connexion.etapes", []],
    [undefined, []],
  ])("lit %j comme %j", (valeur, attendus) => {
    // Act
    const textes = textesDeListe(valeur);

    // Assert
    expect(textes).toEqual(attendus);
  });
});
