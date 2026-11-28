import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { LigneTempsDto } from "../dto/LigneTempsDto";
import { SuiviGatewayHttp } from "./SuiviGatewayHttp";

const VIDE: LigneTempsDto = { patientId: "p/1", du: "2026-11-01", au: "2026-11-14", sejours: [], antibiotiques: [], cultures: [], analyses: [] };

describe("SuiviGatewayHttp", () => {
  it("lit la ligne du temps de la fenêtre par défaut, identifiant encodé, sans borne", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p%2F1/ligne-temps": () => VIDE });

    // Act
    const ligne = await new SuiviGatewayHttp(http).consulterLigneTemps("p/1", null);

    // Assert
    expect(ligne).toEqual({ ...VIDE });
  });

  it("transmet les bornes de la fenêtre demandée", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p-1/ligne-temps?du=2026-10-18&au=2026-10-31": () => ({ ...VIDE,
      patientId: "p-1", du: "2026-10-18", au: "2026-10-31" }) });

    // Act
    const ligne = await new SuiviGatewayHttp(http).consulterLigneTemps("p-1", { du: "2026-10-18", au: "2026-10-31" });

    // Assert
    expect([ligne.du, ligne.au]).toEqual(["2026-10-18", "2026-10-31"]);
  });

  it("laisse passer le refus de l'API (usager introuvable)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p-9/ligne-temps": () => {
      throw new ErreurApi(404, "suivi.patient-introuvable");
    } });

    // Act & Assert
    await expect(new SuiviGatewayHttp(http).consulterLigneTemps("p-9", null)).rejects.toMatchObject({ statut: 404 });
  });
});
