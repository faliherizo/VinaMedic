import { describe, expect, it } from "vitest";
import { resultatAcces } from "./resultatAcces";

describe("resultatAcces", () => {
  it.each([
    ["CONNEXION_REUSSIE", "REUSSI"], ["SECOND_FACTEUR_REUSSI", "REUSSI"], ["CONNEXION_REFUSEE", "REFUSE"], ["SECOND_FACTEUR_REFUSE", "REFUSE"],
    ["REAUTHENTIFICATION_REFUSEE", "REFUSE"], ["DECONNEXION", "INFORMATION"], ["SECOND_FACTEUR_EXIGE", "INFORMATION"],
  ])("classe %s comme %s", (nature, attendu) => {
    // Act
    const resultat = resultatAcces(nature);

    // Assert
    expect(resultat).toBe(attendu);
  });
});
