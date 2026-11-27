import { screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { IntegrationMemoire } from "../../../test/IntegrationMemoire";
import { rendreRoute } from "../../../test/rendu";

const ECOUTEUR = { connecteur: "CLINIBASE-HULL", port: 2575, estChiffre: true, estMutuel: true, estALEcoute: true, connexionsActives: 1,
  dernierMessage: "2026-11-20T15:04:05Z" };

describe("écouteurs MLLP de l'écran Intégration (ST-15, règle 11, UI-67)", () => {
  it("annonce l'absence d'écouteur : les messages arrivent par HTTPS", async () => {
    // Act
    rendreRoute("/administration/integration");

    // Assert
    expect(await screen.findByText("Aucun écouteur MLLP : les messages arrivent par HTTPS.")).toBeInTheDocument();
  });

  it("présente chaque écouteur en lecture seule, sans violation", async () => {
    // Arrange
    const integration = new IntegrationMemoire();
    integration.ecouteurs = [ECOUTEUR, { ...ECOUTEUR, connecteur: "SIL-P", port: 2576, estMutuel: false, estALEcoute: false,
      connexionsActives: 0, dernierMessage: null }, { ...ECOUTEUR, connecteur: "CHSLD", port: 2577, estChiffre: false, estMutuel: false }];

    // Act
    const { container } = rendreRoute("/administration/integration", { integration });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Écouteurs MLLP des connecteurs" });
    expect(within(tableau).getByRole("row", { name: /CLINIBASE-HULL/ })).toHaveTextContent("2575TLS mutuelÀ l'écoute1");
    expect(within(tableau).getByRole("row", { name: /SIL-P/ })).toHaveTextContent("TLSArrêté0Aucun depuis le démarrage");
    expect(within(tableau).getByRole("row", { name: /CHSLD/ })).toHaveTextContent("En clair (adresses autorisées)");
    expect(await violations(container)).toEqual([]);
  });

  it("signale l'échec de lecture des écouteurs", async () => {
    // Arrange
    const integration = new IntegrationMemoire();
    integration.listerEcouteurs = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute("/administration/integration", { integration });

    // Assert
    const section = await screen.findByRole("region", { name: "Écouteurs MLLP" });
    expect(await within(section).findByRole("alert")).toBeInTheDocument();
  });
});
