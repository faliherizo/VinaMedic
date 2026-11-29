import { describe, expect, it } from "vitest";
import { clesDecision } from "../decision/application/cle/clesDecision";
import { clesIntervention } from "../intervention/application/cle/clesIntervention";

/**
 * intervention invalide le cache des alertes de decision sans importer ce module (frontières) : les deux préfixes doivent rester
 * identiques, sinon une alerte close par une intervention resterait affichée « nouvelle » (VM-12, ADR 0052).
 */
describe("clé partagée des alertes", () => {
  it("invalide exactement le préfixe des alertes tenu par decision", () => {
    // Arrange
    const locataire = "0f3c2b1a-0000-4000-8000-00000000d3a0";

    // Act
    const prefixe = clesIntervention.alertesDuTenant(locataire);

    // Assert
    expect(prefixe).toEqual(clesDecision.alertes(locataire));
  });
});
