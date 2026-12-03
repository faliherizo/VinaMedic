import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { NotesMemoire } from "../../../test/NotesMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Depot } from "../../domaine/modele/Depot";

const CHEMIN = "/administration/depots-notes";
const ECHEC: Depot = { id: "depot-1", noteId: "note-1", version: 1, versionRemplacee: null, strategie: "HL7_MDM", statut: "ECHEC", tentatives: 5,
  motif: "connexion-impossible", creeLe: "2026-12-02T15:00:00Z", traiteLe: "2026-12-02T15:05:00Z" };
const DEPOSE: Depot = { ...ECHEC, id: "depot-2", version: 2, versionRemplacee: 1, statut: "DEPOSE", tentatives: 1, motif: null };

function configuration(): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "intervention.depot.administrer"];
  return memoire;
}

function rendre(notes = avecDepots()) {
  return { notes, utilisateur: userEvent.setup(), ...rendreRoute(CHEMIN, { notes, configuration: configuration() }) };
}

function avecDepots(): NotesMemoire {
  const notes = new NotesMemoire();
  notes.depots = [ECHEC, DEPOSE];
  return notes;
}

/** Chaque état de l'écran pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["stratégie et dépôts", async () => { const rendu = rendre(); await screen.findByRole("table"); return rendu; }],
  ["destination HL7 affichée", async () => {
    const rendu = rendre();
    await rendu.utilisateur.selectOptions(await screen.findByLabelText("Stratégie de dépôt"), "HL7_MDM");
    return rendu;
  }],
  ["destination refusée", async () => {
    const rendu = rendre();
    await rendu.utilisateur.selectOptions(await screen.findByLabelText("Stratégie de dépôt"), "HL7_MDM");
    await rendu.utilisateur.click(screen.getByRole("button", { name: "Enregistrer la stratégie" }));
    await screen.findByText(/exige l'hôte et le port/);
    return rendu;
  }],
  ["aucun dépôt", async () => { const rendu = rendre(new NotesMemoire()); await screen.findByText("0 dépôt."); return rendu; }],
];

describe("dépôt des notes au dossier de l'usager (VM-13c, EF-14, ADR 0060)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const constat = await violations(container);

    // Assert
    expect(constat).toEqual([]);
  });

  it("choisit l'envoi HL7 avec la destination du moteur d'interface", async () => {
    // Arrange
    const { utilisateur, notes } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Stratégie de dépôt"), "HL7_MDM");
    await utilisateur.type(screen.getByLabelText("Hôte"), "moteur.cisss.qc.ca");
    await utilisateur.type(screen.getByLabelText("Port"), "2575");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la stratégie" }));

    // Assert
    expect(await screen.findByText("Stratégie enregistrée.")).toBeInTheDocument();
    expect(notes.parametresDepot).toEqual({ strategie: "HL7_MDM", destination: { hote: "moteur.cisss.qc.ca", port: 2575, estTls: true } });
  });

  it("nomme sous l'hôte la destination que le serveur exige", async () => {
    // Arrange
    const { utilisateur } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Stratégie de dépôt"), "HL7_MDM");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la stratégie" }));

    // Assert
    expect(await screen.findByLabelText("Hôte")).toHaveAttribute("aria-invalid", "true");
  });

  it("choisit la récupération sans destination et explique la stratégie choisie", async () => {
    // Arrange
    const { utilisateur, notes } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Stratégie de dépôt"), "RECUPERATION");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la stratégie" }));

    // Assert
    expect(await screen.findByText("Stratégie enregistrée.")).toBeInTheDocument();
    expect(screen.getByText(/récupère chaque note signée par l'API/)).toBeInTheDocument();
    expect(screen.queryByLabelText("Hôte")).not.toBeInTheDocument();
    expect(notes.parametresDepot.strategie).toBe("RECUPERATION");
  });

  it("liste les dépôts en toutes lettres et rejoue celui en échec", async () => {
    // Arrange
    const { utilisateur, notes } = rendre();
    const ligne = (await screen.findByRole("button", { name: "Rejouer le dépôt de la version 1" })).closest("tr");
    expect(ligne).toHaveTextContent("Connexion impossible");
    expect(screen.getByRole("table")).toHaveTextContent("Remplace la version 1");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Rejouer le dépôt de la version 1" }));

    // Assert
    expect(await within(screen.getByRole("table")).findByText("En attente")).toBeInTheDocument();
    expect(notes.depots[0]?.statut).toBe("EN_ATTENTE");
  });

  it("filtre les dépôts par statut", async () => {
    // Arrange
    const { utilisateur } = rendre();
    await screen.findByRole("table");

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Statut"), "DEPOSE");

    // Assert
    expect(await screen.findByText("1 dépôt.")).toBeInTheDocument();
    expect(within(screen.getByRole("table")).queryByRole("button", { name: /Rejouer/ })).not.toBeInTheDocument();
  });

  it("annonce une liste de dépôts indisponible", async () => {
    // Arrange
    const notes = new NotesMemoire();
    notes.estDepotsEnPanne = true;

    // Act
    rendre(notes);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("annonce un rejeu refusé par le serveur", async () => {
    // Arrange
    const notes = avecDepots();
    const { utilisateur } = rendre(notes);
    const rejouer = await screen.findByRole("button", { name: "Rejouer le dépôt de la version 1" });
    notes.depots = [{ ...ECHEC, statut: "DEPOSE" }, DEPOSE];

    // Act
    await utilisateur.click(rejouer);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});
