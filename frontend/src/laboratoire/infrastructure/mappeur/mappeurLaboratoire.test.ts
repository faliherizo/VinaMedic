import { describe, expect, it } from "vitest";
import { versDemandeDesignation, versParametres } from "./mappeurLaboratoire";

describe("mappeurLaboratoire", () => {
  it("garde les catalogues désignés lus de l'API", () => {
    // Act
    const parametres = versParametres({ catalogueSpecimensId: "k-spec", catalogueOrganismesId: null,
      codesObservationOrganisme: [], catalogues: [] });

    // Assert
    expect(parametres).toEqual({ catalogueSpecimensId: "k-spec", catalogueOrganismesId: null, codesObservationOrganisme: [],
      catalogues: [] });
  });

  it("n'envoie aucun catalogue quand rien n'est désigné", () => {
    // Act
    const demande = versDemandeDesignation({ catalogueSpecimensId: null, catalogueOrganismesId: null, codesObservationOrganisme: ["A"] });

    // Assert
    expect(demande).toEqual({ codesObservationOrganisme: ["A"] });
  });
});
