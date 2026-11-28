import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { rendreRoute } from "../../../test/rendu";
import { jetonDeTest } from "../../../test/ConnexionMemoire";
import { CODE_JUSTE, ENROLEMENT, SecondFacteurMemoire } from "../../../test/SecondFacteurMemoire";
import { SessionFactice } from "../../../test/SessionFactice";

const CHEMIN = "/compte/second-facteur";

/** Session émise par la plateforme (compte local ou annuaire) : elle porte la génération du compte. */
function sessionDeLaPlateforme(): SessionFactice {
  return new SessionFactice({ jeton: jetonDeTest({ generation: 1, sub: "mtremblay", locataire: "tenant-a" }), locataire: "tenant-a",
    portee: "locataire", permissionsPlateforme: [] });
}

/** Écran ouvert, second facteur inactif, enrôlement démarré : code QR et clé affichés. */
async function enrolementDemarre(secondFacteur = new SecondFacteurMemoire()) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute(CHEMIN, { secondFacteur, session: sessionDeLaPlateforme() });
  await utilisateur.click(await screen.findByRole("button", { name: "Activer le second facteur" }));
  await screen.findByRole("heading", { level: 2, name: "Activation du second facteur" });
  return { ...rendu, utilisateur, champ: screen.getByLabelText("Code de vérification") };
}

describe("PageSecondFacteur (VM-06, CA-10)", () => {
  it("propose l'activation quand le second facteur est inactif", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { session: sessionDeLaPlateforme() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Second facteur d'authentification" })).toBeInTheDocument();
    expect(await screen.findByRole("heading", { level: 2, name: "Le second facteur n'est pas activé" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche le code QR, marge comprise, et la clé lisible, jamais le QR seul", async () => {
    // Act
    const { container, champ } = await enrolementDemarre();

    // Assert
    const qr = screen.getByRole("img", { name: "Code QR à balayer avec votre application d'authentification" });
    expect(qr).toHaveAttribute("viewBox", "0 0 29 29");
    expect(qr).toHaveAttribute("shape-rendering", "crispEdges");
    expect(Number(qr.getAttribute("width"))).toBeGreaterThanOrEqual(200);
    expect(screen.getByText(ENROLEMENT.cle).tagName).toBe("CODE");
    expect(champ).toHaveAttribute("autocomplete", "one-time-code");
    expect(champ).not.toHaveFocus();
    expect(await violations(container)).toEqual([]);
  });

  it("dit un premier code faux (422) sous le champ, qui reçoit le focus", async () => {
    // Arrange
    const { container, champ, utilisateur } = await enrolementDemarre();
    await utilisateur.type(champ, "654321");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Confirmer l'activation" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Code invalide");
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(champ).toHaveFocus();
    expect(await violations(container)).toEqual([]);
  });

  it("dit un code mal formé (400) sous le champ", async () => {
    // Arrange
    const { champ, utilisateur } = await enrolementDemarre();
    await utilisateur.type(champ, "abc");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Confirmer l'activation" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Saisissez les 6 chiffres de votre application, ou un code de secours.");
  });

  it("confirme par le premier code et montre une fois les dix codes de secours, avec l'avertissement", async () => {
    // Arrange
    const secondFacteur = new SecondFacteurMemoire();
    const { container, champ, utilisateur } = await enrolementDemarre(secondFacteur);
    await utilisateur.type(champ, CODE_JUSTE);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Confirmer l'activation" }));

    // Assert
    const titre = await screen.findByRole("heading", { level: 2, name: "Codes de secours" });
    expect(titre).toHaveFocus();
    const zone = titre.closest("section") ?? document.body;
    expect(within(zone).getAllByRole("listitem")).toHaveLength(10);
    expect(within(zone).getByText(/ils ne seront plus jamais affichés/u)).toBeInTheDocument();
    expect(secondFacteur.estActif).toBe(true);
    expect(screen.queryByRole("img")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une confirmation sans enrôlement en cours par l'alerte commune", async () => {
    // Arrange
    const secondFacteur = new SecondFacteurMemoire();
    secondFacteur.confirmerEnrolement = () => Promise.reject(new ErreurApi(404, "identite.second-facteur.enrolement-introuvable", []));
    const { champ, utilisateur } = await enrolementDemarre(secondFacteur);
    await utilisateur.type(champ, CODE_JUSTE);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Confirmer l'activation" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Aucune activation en cours : recommencez l'activation du second facteur.");
    expect(champ).toHaveAttribute("aria-invalid", "false");
  });

  it("dit le second facteur actif et les codes de secours restants", async () => {
    // Arrange
    const secondFacteur = new SecondFacteurMemoire();
    secondFacteur.estActif = true;
    secondFacteur.codesSecoursRestants = 7;

    // Act
    const { container } = rendreRoute(CHEMIN, { secondFacteur, session: sessionDeLaPlateforme() });

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "Le second facteur est actif" })).toBeInTheDocument();
    expect(screen.getByText("Codes de secours restants : 7.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Activer le second facteur" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce le refus de l'activation (409, déjà actif)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const secondFacteur = new SecondFacteurMemoire();
    secondFacteur.demarrerEnrolement = () => Promise.reject(new ErreurApi(409, "identite.second-facteur.deja-actif", []));
    rendreRoute(CHEMIN, { secondFacteur, session: sessionDeLaPlateforme() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Activer le second facteur" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Le second facteur est déjà actif.");
  });

  it("dit qu'une session du fournisseur d'identité fédéré n'a rien à activer, sans appeler l'API (ADR 0036)", async () => {
    // Arrange
    const secondFacteur = new SecondFacteurMemoire();
    secondFacteur.estEtatRefuse = true;

    // Act
    const { container } = rendreRoute(CHEMIN, { secondFacteur });

    // Assert
    expect(await screen.findByText(/qui gère son propre second facteur/u)).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Activer le second facteur" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une lecture refusée de l'état", async () => {
    // Arrange
    const secondFacteur = new SecondFacteurMemoire();
    secondFacteur.estEtatRefuse = true;

    // Act
    rendreRoute(CHEMIN, { secondFacteur, session: sessionDeLaPlateforme() });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Activer le second facteur" })).not.toBeInTheDocument();
  });
});
