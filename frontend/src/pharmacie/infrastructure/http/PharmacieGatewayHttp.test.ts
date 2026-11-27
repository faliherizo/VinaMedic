import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PharmacieGatewayHttp } from "./PharmacieGatewayHttp";

const ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
const DTO = {
  id: "a-1", code: "PIP-TAZO", libelles: { "fr-CA": "Pipéracilline-tazobactam" }, abreviation: "PIP-TAZO", codeAtc: "J01CR05",
  classeAtc: "J01CR", estSousSurveillance: true, dddEnVigueur: [{ voie: "IV", quantite: 14, unite: "g", effetDu: "2019-01-01" }],
  historiqueDdd: [{ voie: "IV", quantite: 14, unite: "g", effetDu: "2019-01-01" }],
  surveillances: [{ debut: "2024-01-01", fin: "2025-01-01" }, { debut: "2026-01-01" }],
};

function gateway() {
  const http = new ClientHttpFactice({
    [`${ANTIMICROBIENS}?page=2&taille=10`]: () => ({ elements: [DTO], page: 2, taille: 10, total: 11, totalPages: 2 }),
    [ANTIMICROBIENS]: () => ({ id: "a-2" }),
    [`PUT ${ANTIMICROBIENS}/a-1`]: () => undefined,
    [`${ANTIMICROBIENS}/a-1/ddd`]: () => undefined,
    [`${ANTIMICROBIENS}/a-1/surveillance`]: () => undefined,
    [`${ANTIMICROBIENS}/a-1/surveillance/retrait`]: () => undefined,
  });
  return { http, pharmacie: new PharmacieGatewayHttp(http) };
}

describe("PharmacieGatewayHttp", () => {
  it("lit une page en traduisant une période en cours par une fin nulle", async () => {
    // Arrange
    const { pharmacie } = gateway();

    // Act
    const page = await pharmacie.listerAntimicrobiens(2);

    // Assert
    expect(page.page).toBe(2);
    expect(page.totalPages).toBe(2);
    expect(page.elements[0]?.surveillances).toEqual([{ debut: "2024-01-01", fin: "2025-01-01" }, { debut: "2026-01-01", fin: null }]);
    expect(page.elements[0]?.dddEnVigueur).toEqual(DTO.dddEnVigueur);
  });

  it("crée un antimicrobien sans libellé anglais vide", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    const id = await pharmacie.creerAntimicrobien({ code: "VANCO", libelleFrancais: "Vancomycine", libelleAnglais: " ",
      abreviation: "VAN", codeAtc: "J01XA01" });

    // Assert
    expect(id).toBe("a-2");
    expect(http.appels.at(-1)).toEqual({ chemin: ANTIMICROBIENS, corps: { code: "VANCO", libelles: { "fr-CA": "Vancomycine" },
      abreviation: "VAN", codeAtc: "J01XA01" } });
  });

  it("remplace la description avec les deux libellés", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.modifierAntimicrobien("a-1", { libelleFrancais: "Vancomycine", libelleAnglais: "Vancomycin",
      abreviation: "VAN", codeAtc: "J01XA01" });

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${ANTIMICROBIENS}/a-1`, corps: {
      libelles: { "fr-CA": "Vancomycine", "en-CA": "Vancomycin" }, abreviation: "VAN", codeAtc: "J01XA01" } });
  });

  it("envoie une DDD à virgule décimale comme un nombre", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.definirDdd("a-1", { voie: "IV", quantite: "12,5", unite: "g", effetDu: "2026-01-01" });

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ voie: "IV", quantite: 12.5, unite: "g", effetDu: "2026-01-01" });
  });

  it("n'envoie ni quantité ni date absentes", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.definirDdd("a-1", { voie: "IV", quantite: "", unite: "g", effetDu: "" });

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ voie: "IV", unite: "g" });
  });

  it.each([["placement", "surveillance"], ["retrait", "surveillance/retrait"]] as const)(
    "envoie le changement « %s » à sa route", async (changement, suite) => {
      // Arrange
      const { http, pharmacie } = gateway();

      // Act
      await pharmacie.changerSurveillance("a-1", changement, "2026-01-01");

      // Assert
      expect(http.appels.at(-1)).toEqual({ chemin: `${ANTIMICROBIENS}/a-1/${suite}`, corps: { effetDu: "2026-01-01" } });
    });

  it("n'envoie pas de date de surveillance vide", async () => {
    // Arrange
    const { http, pharmacie } = gateway();

    // Act
    await pharmacie.changerSurveillance("a-1", "placement", "");

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({});
  });
});
