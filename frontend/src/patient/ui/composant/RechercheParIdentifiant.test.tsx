import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { FichePatient } from "../../domaine/modele/Patient";

function fiche(numero: number): FichePatient {
  return { id: `p-${String(numero)}`, nom: `Tremblay${String(numero)}`, prenom: "Jeanne", dateNaissance: "1985-04-12",
    etatIdentite: "PROVISOIRE", identifiants: [{ id: `i-${String(numero)}`, typeIdentifiantId: "t-nam", valeurMasquee: "••••99" }], sexeId: null };
}

function patients(nombre: number, valeur = "TREJ85041299"): PatientMemoire {
  const fiches = Array.from({ length: nombre }, (_, rang) => fiche(rang + 1));
  const memoire = new PatientMemoire(fiches, Object.fromEntries(fiches.map((porteur) => [porteur.identifiants[0]?.id ?? "", valeur])));
  memoire.codesTypes = { "t-nam": "NAM" };
  memoire.recherchables = [{ code: "NAM", libelles: { "fr-CA": "Numéro d'assurance maladie" } },
    { code: "DOSSIER", libelles: { "en-CA": "Chart number" } }];
  return memoire;
}

async function rechercher(valeur: string, type = "Numéro d'assurance maladie"): Promise<void> {
  const utilisateur = userEvent.setup();
  const zone = screen.getByRole("search", { name: "Recherche par identifiant" });
  await within(zone).findByRole("option", { name: type });
  await utilisateur.selectOptions(within(zone).getByLabelText("Type d'identifiant"), type);
  if (valeur.length > 0) await utilisateur.type(within(zone).getByLabelText("Valeur exacte de l'identifiant"), valeur);
  await utilisateur.click(within(zone).getByRole("button", { name: "Rechercher par identifiant" }));
}

describe("RechercheParIdentifiant (EF-025)", () => {
  it("trouve le patient par la valeur exacte de son identifiant sans la placer dans l'URL, sans violation d'accessibilité", async () => {
    // Arrange
    const { container, routeur } = rendreRoute("/patients", { patients: patients(1) });

    // Act
    await rechercher(" TREJ85041299 ");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Résultats de la recherche par identifiant" });
    expect(within(tableau).getByRole("link", { name: "Tremblay1" })).toHaveAttribute("href", "/patients/p-1");
    expect(`${routeur.state.location.pathname}${routeur.state.location.search}`).toBe("/patients");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce qu'aucun patient ne correspond à une valeur voisine", async () => {
    // Arrange
    rendreRoute("/patients", { patients: patients(1) });

    // Act
    await rechercher("TREJ85041298");

    // Assert
    expect(await screen.findByText("Aucun patient ne correspond à ces critères.")).toBeInTheDocument();
  });

  it("explique la saisie attendue et n'interroge pas le serveur sans valeur", async () => {
    // Arrange
    rendreRoute("/patients", { patients: patients(1) });

    // Act
    await rechercher("");

    // Assert
    expect(await screen.findByText("Choisissez un type d'identifiant et saisissez sa valeur exacte.")).toBeInTheDocument();
    expect(screen.getByLabelText("Valeur exacte de l'identifiant")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByRole("alert")).toHaveTextContent("Choisissez un type d'identifiant et saisissez sa valeur exacte.");
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("propose le libellé français à défaut de la langue, puis le code", async () => {
    // Arrange
    const memoire = patients(1);
    memoire.recherchables = [{ code: "NAM", libelles: { "fr-CA": "Numéro d'assurance maladie" } }, { code: "DOSSIER", libelles: {} }];

    // Act
    rendreRoute("/patients", { patients: memoire });

    // Assert
    expect(await screen.findByRole("option", { name: "DOSSIER" })).toBeInTheDocument();
  });

  it("pagine les résultats en gardant la valeur recherchée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/patients", { patients: patients(15) });
    await rechercher("TREJ85041299");
    const navigation = await screen.findByRole("navigation", { name: "Pagination" });

    // Act
    await utilisateur.click(within(navigation).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await within(navigation).findByText("Page 2 sur 2")).toBeInTheDocument();
  });

  it("annonce une recherche refusée par le serveur", async () => {
    // Arrange
    const memoire = patients(1);
    memoire.rechercherParIdentifiant = () => Promise.reject(new ErreurApi(403, "commun.acces-refuse"));
    rendreRoute("/patients", { patients: memoire });

    // Act
    await rechercher("TREJ85041299");

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});
