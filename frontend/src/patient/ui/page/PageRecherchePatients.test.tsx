import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { FichePatient } from "../../domaine/modele/Patient";

function fiche(numero: number, nom: string): FichePatient {
  return { id: `p-${String(numero)}`, nom, prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE", identifiants: [], sexeId: null };
}

const PATIENTS = new PatientMemoire([fiche(1, "Tremblay"), fiche(2, "Gagnon")]);
const NOMBREUX = new PatientMemoire(Array.from({ length: 15 }, (_, rang) => fiche(rang, `Tremblay${String(rang)}`)));

describe("PageRecherchePatients", () => {
  it("affiche les patients dont le nom commence par la saisie, sans violation d'accessibilité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/patients", { patients: PATIENTS });
    await utilisateur.type(screen.getByLabelText("Nom (début)"), "tre");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Rechercher" }));

    // Assert
    const tableau = await screen.findByRole("table", { name: "Résultats de la recherche" });
    expect(within(tableau).getByRole("link", { name: "Tremblay" })).toHaveAttribute("href", "/patients/p-1");
    expect(within(tableau).queryByText("Gagnon")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("n'interroge pas le serveur et explique quand le nom compte un seul caractère", async () => {
    // Act
    rendreRoute("/patients?nom=T", { patients: PATIENTS });

    // Assert
    expect(await screen.findByText("Saisissez au moins deux caractères du nom.")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("annonce qu'aucun patient ne correspond", async () => {
    // Act
    rendreRoute("/patients?nom=Inconnu", { patients: PATIENTS });

    // Assert
    expect(await screen.findByText("Aucun patient ne correspond à ces critères.")).toBeInTheDocument();
  });

  it("navigue vers la page suivante en gardant les critères dans l'URL", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/patients?nom=Tre&page=1", { patients: NOMBREUX });
    await screen.findByText("Page 1 sur 2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByText("Page 2 sur 2")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Page suivante" })).toBeDisabled();
  });

  it("traduit l'erreur renvoyée par le serveur", async () => {
    // Arrange
    const enPanne = new PatientMemoire([]);
    enPanne.rechercher = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendreRoute("/patients?nom=Tre", { patients: enPanne });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("revient à la page précédente", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/patients?nom=Tre&page=2", { patients: NOMBREUX });
    await screen.findByText("Page 2 sur 2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page précédente" }));

    // Assert
    expect(await screen.findByText("Page 1 sur 2")).toBeInTheDocument();
  });
});
