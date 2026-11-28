import { describe, expect, it } from "vitest";
import { versParametres } from "./mappeurPharmacie";

describe("mappeurPharmacie", () => {
  it("traduit un catalogue des voies non désigné en null", () => {
    // Act
    const parametres = versParametres({ catalogueVoiesId: null, catalogueUnitesId: "k-unites", catalogues: [], voies: [], unites: [],
      version: 4 });

    // Assert
    expect(parametres).toEqual({ catalogueVoiesId: null, catalogueUnitesId: "k-unites", catalogueMedicamentsId: null, catalogues: [],
      voies: [], unites: [], version: 4 });
  });

  it("garde le catalogue des médicaments désigné (VM-04)", () => {
    // Act
    const parametres = versParametres({ catalogueMedicamentsId: "k-medicaments", catalogues: [], voies: [], unites: [], version: 1 });

    // Assert
    expect(parametres.catalogueMedicamentsId).toBe("k-medicaments");
  });
});
