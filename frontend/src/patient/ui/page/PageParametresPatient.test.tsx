import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { ParametresPatient } from "../../domaine/modele/Patient";

const PARAMETRES: ParametresPatient = { catalogueSexesId: null,
  catalogues: [{ id: "k-s", code: "sexe", libelles: { "fr-CA": "Sexes" } }], sexes: [] };

function memoire(parametres: ParametresPatient = PARAMETRES): PatientMemoire {
  const patients = new PatientMemoire([]);
  patients.parametres = parametres;
  return patients;
}

describe("PageParametresPatient", () => {
  it("indique l'absence de catalogue désigné", async () => {
    // Act
    const { container } = rendreRoute("/administration/patients", { patients: memoire() });

    // Assert
    expect(await screen.findByRole("definition")).toHaveTextContent("Aucun");
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("présente le catalogue désigné et ses valeurs, retirées comprises", async () => {
    // Act
    rendreRoute("/administration/patients", { patients: memoire({ ...PARAMETRES, catalogueSexesId: "k-s", sexes: [
      { id: "s-f", code: "F", libelles: { "fr-CA": "Féminin" }, estEnVigueur: true },
      { id: "s-z", code: "Z", libelles: { "fr-CA": "Ancien" }, estEnVigueur: false }] }) });

    // Assert
    expect(await screen.findByRole("definition")).toHaveTextContent("sexe — Sexes");
    const tableau = screen.getByRole("table", { name: "Valeurs du catalogue désigné" });
    expect(within(tableau).getByRole("cell", { name: "Féminin" })).toBeInTheDocument();
    expect(within(tableau).getByRole("cell", { name: "Retirée" })).toBeInTheDocument();
  });

  it("désigne le catalogue des sexes dans une modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const patients = memoire();
    const { container } = rendreRoute("/administration/patients", { patients });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les paramètres" }));
    const modale = screen.getByRole("dialog", { name: "Paramètres des patients" });
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale).getByLabelText("Catalogue des sexes"), "k-s");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await screen.findByText("sexe — Sexes")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(patients.parametres.catalogueSexesId).toBe("k-s");
  });

  it("explique un catalogue refusé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const patients = memoire();
    patients.designer = () => Promise.reject(new Error("panne"));
    rendreRoute("/administration/patients", { patients });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les paramètres" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("signale l'échec de lecture des paramètres", async () => {
    // Arrange
    const patients = memoire();
    patients.lireParametres = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute("/administration/patients", { patients });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("ferme la modale sans enregistrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/patients", { patients: memoire() });
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier les paramètres" }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
