import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { EntreeJournalAcces } from "../../domaine/modele/JournalAcces";
import { violations } from "../../../test/accessibilite";
import { JournalAccesEnPanne, JournalAccesMemoire, JournalAccesVerificationEnCours } from "../../../test/JournalAccesMemoire";
import { rendreRoute } from "../../../test/rendu";

const entree = (rang: number, nature: string, sujet: string): EntreeJournalAcces => ({ horodatage: `2026-12-0${String(1 + (rang % 5))}T13:00:00Z`,
  nature, sujet, methode: "locale", origine: "10.0.0.8", detail: "", chainage: { rang, precedente: "a".repeat(64), empreinte: "b".repeat(64) } });

function memoire(): JournalAccesMemoire {
  return new JournalAccesMemoire([...Array.from({ length: 22 }, (_valeur, indice) => entree(25 - indice, indice % 2 === 0 ? "CONNEXION_REUSSIE"
    : "CONNEXION_REFUSEE", indice % 2 === 0 ? "jtremblay" : "")),
  { horodatage: "2026-11-01T08:00:00Z", nature: "DECONNEXION", sujet: "", methode: "", origine: "", detail: "", chainage: null }]);
}

describe("PageJournalAcces", () => {
  it("liste les accès avec leur résultat écrit et pagine côté serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/journal-acces", { journalAcces: memoire() });
    await screen.findByRole("table", { name: /Entrées du journal des accès/ }, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("row", { name: /^Hors chaîne .* Déconnexion Information/ })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre par nature et sujet, en portant les filtres dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const journal = memoire();
    rendreRoute("/administration/journal-acces", { journalAcces: journal });
    const filtres = await screen.findByRole("form", { name: "Filtres du journal des accès" }, { timeout: 5000 });
    await utilisateur.click(within(filtres).getByRole("checkbox", { name: "Connexion refusée" }));

    // Act
    await utilisateur.click(within(filtres).getByRole("button", { name: "Filtrer" }));

    // Assert
    expect(await screen.findAllByRole("row", { name: /Connexion refusée Refusé/ })).toHaveLength(11);
    expect(journal.demandes.at(-1)).toEqual({ natures: ["CONNEXION_REFUSEE"], sujet: "", debut: "", fin: "" });
  });

  it("relit les filtres d'une adresse partagée", async () => {
    // Act
    rendreRoute("/administration/journal-acces?nature=CONNEXION_REUSSIE&sujet=jtremblay", { journalAcces: memoire() });

    // Assert
    expect(await screen.findAllByRole("row", { name: /Connexion réussie Réussi jtremblay/ }, { timeout: 5000 })).toHaveLength(11);
    expect(screen.getByRole("checkbox", { name: "Connexion réussie" })).toBeChecked();
    expect(screen.getByLabelText("Identifiant de connexion")).toHaveValue("jtremblay");
  });

  it("montre le maillon d'une entrée dans une modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesMemoire([entree(3, "CONNEXION_REUSSIE",
      "jtremblay")]) });
    const detail = await screen.findByRole("button", { name: "Détail de l'entrée 3" }, { timeout: 5000 });

    // Act
    await utilisateur.click(detail);

    // Assert
    const modale = screen.getByRole("dialog", { name: "Détail de l'entrée" });
    expect(within(modale).getByText("b".repeat(64))).toBeInTheDocument();
    expect(within(modale).getByText("a".repeat(64))).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("vérifie l'intégrité à la demande et nomme le premier rang altéré", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesMemoire([],
      { estIntegre: false, maillons: 9, premierRangAltere: 4 }) });
    await screen.findByText("Aucun accès pour ces critères.", undefined, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Vérifier l'intégrité" }));

    // Assert
    expect(await screen.findByText("Chaîne altérée à partir de l'entrée 4.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une chaîne intègre avec le nombre d'entrées vérifiées", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesMemoire([], { estIntegre: true, maillons: 1,
      premierRangAltere: null }) });
    await screen.findByText("Aucun accès pour ces critères.", undefined, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Vérifier l'intégrité" }));

    // Assert
    expect(await screen.findByText("Chaîne intègre : 1 entrée vérifiée.")).toBeInTheDocument();
  });

  it("annonce l'erreur du serveur sans afficher de tableau", async () => {
    // Act
    const { container } = rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesEnPanne() });

    // Assert
    expect(await screen.findByRole("alert", undefined, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("nomme le détail d'une entrée hors chaîne par sa nature et son moment", async () => {
    // Act
    rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesMemoire([{ horodatage: "2026-11-01T08:00:00Z",
      nature: "DECONNEXION", sujet: "", methode: "", origine: "", detail: "", chainage: null }]) });

    // Assert
    expect(await screen.findByRole("button", { name: /^Détail de l'entrée Déconnexion du / }, { timeout: 5000 })).toBeInTheDocument();
  });

  it("relit une période d'une adresse partagée et ramène une page illisible à la première", async () => {
    // Act
    rendreRoute("/administration/journal-acces?debut=2026-12-02&fin=2026-12-03&page=abc", { journalAcces: memoire() });

    // Assert
    const tableau = await screen.findByRole("table", { name: /Entrées du journal des accès/ }, { timeout: 5000 });
    expect(within(tableau).getAllByRole("row")).toHaveLength(9);
  });

  it("montre une entrée hors chaîne dans la modale, puis la ferme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesMemoire([{ horodatage: "2026-11-01T08:00:00Z",
      nature: "CONNEXION_REFUSEE", sujet: "jtremblay", methode: "", origine: "", detail: "mot de passe erroné", chainage: null }]) });
    await utilisateur.click(await screen.findByRole("button", { name: /^Détail de l'entrée Connexion refusée du / }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog", { name: "Détail de l'entrée" });
    expect(within(modale).getByText("mot de passe erroné")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce une vérification en cours", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesVerificationEnCours() });
    await screen.findByText("Aucun accès pour ces critères.", undefined, { timeout: 5000 });
    const verifier = screen.getByRole("button", { name: "Vérifier l'intégrité" });

    // Act
    await utilisateur.click(verifier);

    // Assert
    expect(await screen.findByText("Chargement…")).toBeInTheDocument();
  });

  it("annonce l'échec de la vérification", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal-acces", { journalAcces: new JournalAccesEnPanne() });
    const verifier = await screen.findByRole("button", { name: "Vérifier l'intégrité" }, { timeout: 5000 });

    // Act
    await utilisateur.click(verifier);

    // Assert
    expect(await screen.findAllByRole("alert", undefined, { timeout: 5000 })).toHaveLength(2);
  });
});
