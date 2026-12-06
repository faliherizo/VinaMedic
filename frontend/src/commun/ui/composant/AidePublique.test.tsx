import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreRoute } from "../../../test/rendu";

describe("aide des écrans publics (VM-22, EF-01)", () => {
  it.each([
    ["/connexion", "Aide — Connexion",
      "Choisissez votre organisation dans la liste, ou ouvrez le lien de connexion reçu de votre administrateur : il désigne déjà votre organisation."],
    ["/connexion/mot-de-passe-oublie", "Aide — Mot de passe oublié", "Saisissez le code de votre organisation et votre identifiant."],
    ["/connexion/reinitialisation", "Aide — Nouveau mot de passe", "Saisissez le nouveau mot de passe en respectant les règles affichées."],
  ])("sur %s, se déplie et montre objet, étapes et notions, sans violation", async (chemin, resume, etape) => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(chemin);

    // Act
    await utilisateur.click(await screen.findByText(resume));

    // Assert
    const aide = screen.getByText(resume).closest("details");
    expect(aide).toHaveAttribute("open");
    expect(within(aide as HTMLElement).getByRole("heading", { name: "Étapes principales" })).toBeVisible();
    expect(within(aide as HTMLElement).getByText(etape)).toBeVisible();
    expect(await violations(container)).toEqual([]);
  });

  it("est rédigée en en-CA", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/connexion/mot-de-passe-oublie", { langue: "en-CA" });

    // Act
    await utilisateur.click(await screen.findByText("Help — Forgot password"));

    // Assert
    expect(screen.getByText("Enter your organization code and your username.")).toBeVisible();
  });

  it("reste repliée à l'ouverture de la page", async () => {
    // Arrange
    rendreRoute("/connexion");

    // Act
    const resume = await screen.findByText("Aide — Connexion");

    // Assert
    expect(resume.closest("details")).not.toHaveAttribute("open");
  });
});
