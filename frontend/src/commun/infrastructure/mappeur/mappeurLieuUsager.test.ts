import { describe, expect, it } from "vitest";
import { versLieuUsager } from "./mappeurLieuUsager";

describe("versLieuUsager", () => {
  it("garde le code de l'installation et le nom de l'unité", () => {
    // Arrange
    const dto = { installationId: "i-1", installationCode: "HBC", uniteId: "u-1", uniteNom: "Soins intensifs" };

    // Act
    const lieu = versLieuUsager(dto);

    // Assert
    expect(lieu).toEqual({ installationCode: "HBC", uniteNom: "Soins intensifs" });
  });

  it("rend une unité nulle quand aucun mouvement ne la désigne", () => {
    // Act
    const lieu = versLieuUsager({ installationId: "i-1", installationCode: "HBC", uniteId: null, uniteNom: null });

    // Assert
    expect(lieu).toEqual({ installationCode: "HBC", uniteNom: null });
  });

  it("rend nul un lieu nul dans la réponse (sans séjour en cours ou hors de la portée)", () => {
    // Act
    const lieu = versLieuUsager(null);

    // Assert
    expect(lieu).toBeNull();
  });
});
