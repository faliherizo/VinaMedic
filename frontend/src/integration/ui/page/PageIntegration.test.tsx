import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { IntegrationMemoire } from "../../../test/IntegrationMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Connecteur, MessageEnException } from "../../domaine/modele/Integration";

const CHEMIN = "/administration/integration";
const CLINIBASE: Connecteur = { id: "c-hull", code: "CLINIBASE-HULL", nom: "Clinibase Hull", systemeSource: "CLINIBASE",
  installationId: "i-hull", typeDossier: "DOSSIER", typeProvincial: "NAM", estActif: true };
const ANCIEN: Connecteur = { ...CLINIBASE, id: "c-old", code: "ANCIEN", nom: "Ancien", typeProvincial: null, estActif: false };
const HULL = { id: "i-hull", code: "HULL", nom: "Hôpital de Hull" };

function exception(numero: number, connecteurId = "c-hull"): MessageEnException {
  return { id: `m-${String(numero)}`, connecteurId, controle: `MSG-000${String(numero)}`, evenement: "A01",
    motif: "integration.unite-inconnue", recuLe: "2026-11-02T13:30:00Z" };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrirCreation(integration: IntegrationMemoire) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute(CHEMIN, { integration });
  await utilisateur.click(await screen.findByRole("button", { name: "Nouveau connecteur" }));
  return { utilisateur, ...rendu };
}

describe("PageIntegration", () => {
  it("liste les connecteurs et les messages en exception avec leur motif", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { integration: new IntegrationMemoire([CLINIBASE, ANCIEN], [exception(1)]) });

    // Assert
    expect(await screen.findByRole("cell", { name: "CLINIBASE-HULL — Clinibase Hull" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "DOSSIER / NAM" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Réactiver ANCIEN" })).toBeInTheDocument();
    expect(await screen.findByRole("cell", { name: "A01 · MSG-0001" })).toBeInTheDocument();
    expect(screen.getByText(/Le code d'unité reçu ne correspond à aucune unité/)).toBeInTheDocument();
    expect(screen.getAllByRole("cell", { name: "CLINIBASE-HULL" })).toHaveLength(1);
    expect(await violations(container)).toEqual([]);
  });

  it("indique l'absence de connecteur et de message en exception", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucun connecteur n'est configuré.")).toBeInTheDocument();
    expect(await screen.findByText("Aucun message en exception.")).toBeInTheDocument();
  });

  it("signale le connecteur inconnu d'un message en exception", async () => {
    // Act
    rendreRoute(CHEMIN, { integration: new IntegrationMemoire([], [exception(1, "c-supprime")]) });

    // Assert
    expect(await screen.findByRole("cell", { name: "—" })).toBeInTheDocument();
  });

  it("annonce un refus de lecture des connecteurs et des exceptions", async () => {
    // Arrange
    const integration = new IntegrationMemoire();
    integration.listerConnecteurs = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    integration.listerExceptions = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendreRoute(CHEMIN, { integration });

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("alert")).toHaveLength(2); });
  });

  it("pagine les messages en exception", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { integration: new IntegrationMemoire([CLINIBASE], [exception(1), exception(2), exception(3)]) });
    await screen.findByRole("cell", { name: "A01 · MSG-0001" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "A01 · MSG-0003" })).toBeInTheDocument();
  });

  it("crée un connecteur avec l'installation et les types du tenant", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrirCreation(new IntegrationMemoire([], [], [HULL], ["DOSSIER", "NAM"]));
    await utilisateur.type(within(modale()).getByLabelText(/^Code/), "CLINIBASE-HULL");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Clinibase Hull");
    await utilisateur.type(within(modale()).getByLabelText(/^Système source/), "CLINIBASE");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Installation émettrice"),
      await within(modale()).findByRole("option", { name: "HULL — Hôpital de Hull" }));
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type d'identifiant du dossier (MR)"), "DOSSIER");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type d'identifiant provincial (JHN)"), "NAM");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "CLINIBASE-HULL — Clinibase Hull" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "DOSSIER / NAM" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("crée un connecteur sans type provincial", async () => {
    // Arrange
    const { utilisateur } = await ouvrirCreation(new IntegrationMemoire([], [], [HULL], ["DOSSIER"]));
    await utilisateur.type(within(modale()).getByLabelText(/^Code/), "CLINIBASE-HULL");
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Clinibase Hull");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Installation émettrice"),
      await within(modale()).findByRole("option", { name: "HULL — Hôpital de Hull" }));
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type d'identifiant du dossier (MR)"), "DOSSIER");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "DOSSIER" })).toBeInTheDocument();
  });

  it("explique chaque champ refusé dans la modale", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrirCreation(new IntegrationMemoire([], [], [HULL], ["DOSSIER"]));
    await utilisateur.type(within(modale()).getByLabelText(/^Code/), "minuscules");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez un code de 1 à 30 caractères : majuscules, chiffres, _ et -."))
      .toBeInTheDocument();
    expect(within(modale()).getByLabelText("Installation émettrice"))
      .toHaveAccessibleDescription("Choisissez une installation active de votre organisation.");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un code de connecteur déjà utilisé", async () => {
    // Arrange
    const { utilisateur } = await ouvrirCreation(new IntegrationMemoire([CLINIBASE], [], [HULL], ["DOSSIER"]));
    await utilisateur.type(within(modale()).getByLabelText(/^Code/), "CLINIBASE-HULL");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Installation émettrice"),
      await within(modale()).findByRole("option", { name: "HULL — Hôpital de Hull" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le connecteur" }));

    // Assert
    expect(await within(modale()).findByText("Ce code de connecteur est déjà utilisé.")).toBeInTheDocument();
  });

  it("désactive un connecteur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { integration: new IntegrationMemoire([CLINIBASE, ANCIEN]) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Désactiver CLINIBASE-HULL" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Réactiver CLINIBASE-HULL" })).toBeInTheDocument();
    expect(screen.getAllByRole("cell", { name: "Désactivé" })).toHaveLength(2);
  });

  it("annonce un refus de changement d'état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const integration = new IntegrationMemoire([CLINIBASE]);
    integration.changerEtat = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    rendreRoute(CHEMIN, { integration });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Désactiver CLINIBASE-HULL" }));

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
  });
});
