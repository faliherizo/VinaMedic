import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { IntegrationMemoire } from "../../../test/IntegrationMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Connecteur } from "../../domaine/modele/Integration";

const CHEMIN = "/administration/migration";
const CLINIBASE: Connecteur = { id: "c-hull", code: "CLINIBASE-HULL", nom: "Clinibase Hull", systemeSource: "CLINIBASE",
  installationId: "i-hull", typeDossier: "DOSSIER", typeProvincial: "NAM", estActif: true };
const ANCIEN: Connecteur = { ...CLINIBASE, id: "c-old", code: "ANCIEN", nom: "Ancien", estActif: false };
const LOT = "FHS|^~\\\\&|CLINIBASE\nMSH|^~\\\\&|CLINIBASE|HULL|VinaMedic|SQO|2020||ADT^A01|H-1|P|2.5\nMSH|illisible\nFTS|1";

describe("PageMigration", () => {
  it("charge un lot et affiche son rapport de réconciliation puis l'historique (ST-10, CA-1)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { integration: new IntegrationMemoire([CLINIBASE, ANCIEN]) });
    expect(await screen.findByText("Aucun lot chargé.", {}, { timeout: 5000 })).toBeInTheDocument();
    await screen.findByRole("option", { name: "CLINIBASE-HULL — Clinibase Hull" });
    expect(screen.queryByRole("option", { name: "ANCIEN — Ancien" })).not.toBeInTheDocument();
    await utilisateur.upload(screen.getByLabelText("Fichier du lot"), new File([LOT], "historique.hl7", { type: "text/plain" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Charger le lot" }));

    // Assert
    expect(await screen.findByRole("heading", { name: "Rapport de réconciliation — CLINIBASE-HULL" })).toBeInTheDocument();
    expect(screen.getAllByText("50 %")).not.toHaveLength(0);
    expect(screen.getByRole("row", { name: /sans-controle/ })).toBeInTheDocument();
    expect(await screen.findByRole("table", { name: "Lots chargés" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse un lot sans fichier et explique pourquoi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { integration: new IntegrationMemoire([CLINIBASE]) });
    await screen.findByRole("option", { name: "CLINIBASE-HULL — Clinibase Hull" }, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Charger le lot" }));

    // Assert
    expect(await screen.findByText("Le fichier ne contient aucun message HL7 : choisissez le fichier du lot.")).toBeInTheDocument();
  });

  it("annonce un refus de lecture de l'historique des lots", async () => {
    // Arrange
    const integration = new IntegrationMemoire([CLINIBASE]);
    integration.estLotsRefuses = true;

    // Act
    rendreRoute(CHEMIN, { integration });

    // Assert
    expect(await screen.findByRole("alert", {}, { timeout: 5000 })).toBeInTheDocument();
  });
});

