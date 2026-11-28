import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { MicrobiologieGatewayHttp } from "./MicrobiologieGatewayHttp";

const PAGE = { elements: [{ id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [] }],
  page: 2, taille: 10, total: 11, totalPages: 2 };

describe("MicrobiologieGatewayHttp", () => {
  it("lit une page des antibiogrammes de l'usager, identifiant encodé, taille de page commune", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p%2F1/antibiogrammes?page=2&taille=10": () => PAGE });

    // Act
    const page = await new MicrobiologieGatewayHttp(http).listerAntibiogrammes("p/1", 2);

    // Assert
    expect(page).toEqual({ elements: [{ id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [] }],
      page: 2, totalPages: 2, total: 11 });
  });

  it("laisse passer le refus de l'API (usager introuvable)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p-9/antibiogrammes?page=1&taille=10": () => {
      throw new ErreurApi(404, "microbiologie.patient-introuvable");
    } });

    // Act & Assert
    await expect(new MicrobiologieGatewayHttp(http).listerAntibiogrammes("p-9", 1)).rejects.toMatchObject({ statut: 404 });
  });
});
