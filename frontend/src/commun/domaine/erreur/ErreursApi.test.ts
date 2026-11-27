import { describe, expect, it } from "vitest";
import { ErreurApi } from "./ErreursApi";

describe("ErreurApi", () => {
  it("retrouve le code d'erreur d'un champ", () => {
    // Arrange
    const erreur = new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "patient.demasquage.motif-requis" }]);

    // Act
    const code = erreur.erreurDuChamp("motif");

    // Assert
    expect(code).toBe("patient.demasquage.motif-requis");
    expect(erreur.erreurDuChamp("nom")).toBeUndefined();
  });
});
