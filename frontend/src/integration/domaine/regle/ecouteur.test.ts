import { describe, expect, it } from "vitest";
import { cleChiffrement } from "./ecouteur";

describe("chiffrement d'un écouteur MLLP (ST-15)", () => {
  it.each([
    [{ estChiffre: true, estMutuel: true }, "integration.ecouteurs.chiffrement.mutuel"],
    [{ estChiffre: true, estMutuel: false }, "integration.ecouteurs.chiffrement.tls"],
    [{ estChiffre: false, estMutuel: false }, "integration.ecouteurs.chiffrement.clair"],
  ])("désigne le libellé de %o", (ecouteur, attendue) => {
    // Act
    const cle = cleChiffrement(ecouteur);

    // Assert
    expect(cle).toBe(attendue);
  });
});
