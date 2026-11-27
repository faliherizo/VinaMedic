import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { LaboratoireGatewayHttp } from "./LaboratoireGatewayHttp";

const PARAMETRES = "/api/v1/laboratoire/parametres";
const ORGANISMES = { id: "k-org", code: "organisme", libelles: { "fr-CA": "Organismes" } };

function gateway(reponse: unknown) {
  const http = new ClientHttpFactice({ [PARAMETRES]: (corps?: unknown) => (corps === undefined ? reponse : undefined) });
  return { http, laboratoire: new LaboratoireGatewayHttp(http) };
}

describe("LaboratoireGatewayHttp", () => {
  it("lit les paramètres en traduisant les catalogues absents en null", async () => {
    // Arrange
    const { laboratoire } = gateway({ catalogueOrganismesId: "k-org", codesObservationOrganisme: ["11475-1"],
      catalogues: [ORGANISMES] });

    // Act
    const parametres = await laboratoire.lireParametres();

    // Assert
    expect(parametres).toEqual({ catalogueSpecimensId: null, catalogueOrganismesId: "k-org",
      codesObservationOrganisme: ["11475-1"], catalogues: [ORGANISMES] });
  });

  it("désigne en omettant les catalogues non désignés", async () => {
    // Arrange
    const { http, laboratoire } = gateway({});

    // Act
    await laboratoire.designer({ catalogueSpecimensId: "k-spec", catalogueOrganismesId: null, codesObservationOrganisme: ["ORG"] });

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: PARAMETRES, corps: { catalogueSpecimensId: "k-spec", codesObservationOrganisme: ["ORG"] } });
  });

  it("transmet les deux catalogues désignés", async () => {
    // Arrange
    const { http, laboratoire } = gateway({});

    // Act
    await laboratoire.designer({ catalogueSpecimensId: "k-spec", catalogueOrganismesId: "k-org", codesObservationOrganisme: [] });

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ catalogueSpecimensId: "k-spec", catalogueOrganismesId: "k-org",
      codesObservationOrganisme: [] });
  });
});
