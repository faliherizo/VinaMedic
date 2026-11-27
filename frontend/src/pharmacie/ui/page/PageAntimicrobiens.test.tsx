import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { PharmacieMemoire } from "../../../test/PharmacieMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Antimicrobien } from "../../domaine/modele/Antimicrobien";

const CHEMIN = "/administration/antimicrobiens";
const PIP_TAZO: Antimicrobien = {
  id: "a-pip", code: "PIP-TAZO", libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" },
  abreviation: "P/T", codeAtc: "J01CR05", classeAtc: "J01CR", estSousSurveillance: true,
  dddEnVigueur: [{ voie: "IV", quantite: 14, unite: "g", effetDu: "2019-01-01" }],
  historiqueDdd: [{ voie: "IV", quantite: 14, unite: "g", effetDu: "2019-01-01" }],
  surveillances: [{ debut: "2024-01-01", fin: "2025-01-01" }, { debut: "2026-01-01", fin: null }],
};
const VANCO: Antimicrobien = {
  id: "a-van", code: "VANCO", libelles: { "fr-CA": "Vancomycine" }, abreviation: "VAN", codeAtc: "J01XA01", classeAtc: "J01XA",
  estSousSurveillance: false, dddEnVigueur: [], historiqueDdd: [], surveillances: [],
};

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrir(nom: string, pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO]), langue = "fr-CA") {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute(CHEMIN, { pharmacie, langue });
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, pharmacie, ...rendu };
}

async function fermeture(): Promise<void> {
  await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
}

describe("PageAntimicrobiens", () => {
  it("liste les antimicrobiens avec leur classe, leur DDD en vigueur et leur état de surveillance", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { pharmacie: new PharmacieMemoire([VANCO, PIP_TAZO]) });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Antimicrobiens" })).toBeInTheDocument();
    const lignes = within(await screen.findByRole("table", { name: "Antimicrobiens de l'organisation" })).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("PIP-TAZO — Pipéracilline-tazobactam");
    expect(lignes[1]).toHaveTextContent("Abréviation : P/T");
    expect(lignes[1]).toHaveTextContent("J01CR05 (classe J01CR)");
    expect(lignes[1]).toHaveTextContent("IV : 14 g");
    expect(lignes[1]).toHaveTextContent("Sous surveillance");
    expect(lignes[2]).toHaveTextContent("Aucune");
    expect(lignes[2]).toHaveTextContent("Non surveillé");
    expect(screen.getByRole("button", { name: "Retirer PIP-TAZO de la surveillance" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Placer VANCO sous surveillance" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique qu'aucun antimicrobien n'est configuré", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucun antimicrobien n'est encore configuré pour votre organisation.")).toBeInTheDocument();
  });

  it("annonce un refus de lecture", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();
    pharmacie.listerAntimicrobiens = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendreRoute(CHEMIN, { pharmacie });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("pagine la liste côté serveur", async () => {
    // Arrange
    const nombreux = Array.from({ length: 11 }, (_, rang) => ({ ...VANCO, id: `a-${String(rang)}`, code: `MOL-${String(rang).padStart(2, "0")}` }));
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { pharmacie: new PharmacieMemoire(nombreux) });
    await screen.findByText("Page 1 sur 2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByText(/MOL-10 — Vancomycine/)).toBeInTheDocument();
    expect(screen.getByText("Page 2 sur 2")).toBeInTheDocument();
  });

  it("ajoute un antimicrobien dans la modale en normalisant ses codes", async () => {
    // Arrange
    const { utilisateur, pharmacie, container } = await ouvrir("Nouvel antimicrobien", new PharmacieMemoire());
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Code"), " mero ");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Méropénem");
    await utilisateur.type(within(modale()).getByLabelText("Libellé anglais (facultatif)"), "Meropenem");
    await utilisateur.type(within(modale()).getByLabelText("Abréviation locale"), "MER");
    await utilisateur.type(within(modale()).getByLabelText("Code ATC"), "j01dh02");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'antimicrobien" }));

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens).toEqual([expect.objectContaining({ code: "MERO", codeAtc: "J01DH02", abreviation: "MER",
      libelles: { "fr-CA": "Méropénem", "en-CA": "Meropenem" } })]);
    expect(await screen.findByText(/MERO — Méropénem/)).toBeInTheDocument();
  });

  it("explique sous le champ un code refusé, sans violation d'accessibilité", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Nouvel antimicrobien");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "PIP TAZO");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'antimicrobien" }));

    // Assert
    const champ = within(modale()).getByLabelText("Code");
    await waitFor(() => { expect(champ).toHaveAttribute("aria-invalid", "true"); });
    expect(champ).toHaveAccessibleDescription(/Saisissez un code de 1 à 40 caractères/);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un code déjà utilisé", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouvel antimicrobien");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "VANCO");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer l'antimicrobien" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code d'antimicrobien est déjà utilisé.");
  });

  it("modifie la description préremplie sans changer le code", async () => {
    // Arrange
    const { utilisateur, pharmacie, container } = await ouvrir("Modifier PIP-TAZO");
    expect(within(modale()).getByLabelText("Libellé anglais (facultatif)")).toHaveValue("Piperacillin-tazobactam");
    expect(await violations(container)).toEqual([]);
    await utilisateur.clear(within(modale()).getByLabelText("Abréviation locale"));
    await utilisateur.type(within(modale()).getByLabelText("Abréviation locale"), "PTZ");
    await utilisateur.clear(within(modale()).getByLabelText("Libellé anglais (facultatif)"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la description" }));

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens.find((antimicrobien) => antimicrobien.id === "a-pip")).toEqual(expect.objectContaining({
      code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam" } }));
  });

  it("explique une abréviation refusée lors d'une modification", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Modifier VANCO");
    await utilisateur.clear(within(modale()).getByLabelText("Abréviation locale"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la description" }));

    // Assert
    const champ = within(modale()).getByLabelText("Abréviation locale");
    await waitFor(() => { expect(champ).toHaveAttribute("aria-invalid", "true"); });
    expect(champ).toHaveAccessibleDescription(/Saisissez une abréviation de 1 à 20 caractères/);
    expect(await violations(container)).toEqual([]);
  });

  it("préremplit un libellé français absent par une saisie vide", async () => {
    // Arrange
    const sansLibelles = { ...VANCO, libelles: {} };

    // Act
    await ouvrir("Modifier VANCO", new PharmacieMemoire([sansLibelles]));

    // Assert
    expect(within(modale()).getByLabelText("Libellé français")).toHaveValue("");
    expect(within(modale()).getByLabelText("Libellé anglais (facultatif)")).toHaveValue("");
  });

  it("montre l'historique des DDD et ajoute une révision datée à virgule décimale", async () => {
    // Arrange
    const { utilisateur, pharmacie, container } = await ouvrir("DDD de PIP-TAZO");
    expect(within(modale()).getByText("IV : 14 g, en vigueur dès le 2019-01-01")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Voie d'administration"), "iv");
    await utilisateur.type(within(modale()).getByLabelText("Quantité"), "12,5");
    await utilisateur.type(within(modale()).getByLabelText("Unité"), "g");
    await utilisateur.type(within(modale()).getByLabelText("En vigueur à partir du"), "2026-01-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la DDD" }));

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[0]?.historiqueDdd).toHaveLength(2);
    expect(await screen.findByText("IV : 12,5 g")).toBeInTheDocument();
  });

  it("indique qu'aucune DDD n'est définie et explique une quantité refusée", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("DDD de VANCO");
    expect(within(modale()).getByText("Aucune DDD n'est définie.")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter la DDD" }));

    // Assert
    const champ = within(modale()).getByLabelText("Quantité");
    await waitFor(() => { expect(champ).toHaveAttribute("aria-invalid", "true"); });
    expect(champ).toHaveAccessibleDescription(/Saisissez une quantité supérieure à 0/);
    expect(await violations(container)).toEqual([]);
  });

  it("place une molécule sous surveillance à une date", async () => {
    // Arrange
    const { utilisateur, pharmacie, container } = await ouvrir("Placer VANCO sous surveillance");
    expect(within(modale()).getByText("Jamais sous surveillance.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale()).getByLabelText("Date"), "2026-12-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Placer sous surveillance" }));

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[1]?.surveillances).toEqual([{ debut: "2026-12-01", fin: null }]);
    expect(await screen.findByRole("button", { name: "Retirer VANCO de la surveillance" })).toBeInTheDocument();
  });

  it("retire une molécule de la surveillance en gardant ses périodes", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Retirer PIP-TAZO de la surveillance");
    expect(within(modale()).getByText("Du 2024-01-01 jusqu'au 2025-01-01 (exclu)")).toBeInTheDocument();
    expect(within(modale()).getByText("Depuis le 2026-01-01")).toBeInTheDocument();
    await utilisateur.type(within(modale()).getByLabelText("Date"), "2026-06-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Retirer de la surveillance" }));

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[0]?.surveillances).toEqual([{ debut: "2024-01-01", fin: "2025-01-01" },
      { debut: "2026-01-01", fin: "2026-06-01" }]);
  });

  it("exige la date d'un changement de surveillance", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir("Placer VANCO sous surveillance");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Placer sous surveillance" }));

    // Assert
    const champ = within(modale()).getByLabelText("Date");
    await waitFor(() => { expect(champ).toHaveAttribute("aria-invalid", "true"); });
    expect(champ).toHaveAccessibleDescription("Ce champ est requis.");
    expect(await violations(container)).toEqual([]);
  });

  it("ferme une modale sans rien enregistrer", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Modifier VANCO");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[1]).toEqual(VANCO);
  });

  it("présente l'écran en anglais avec les libellés anglais et les nombres anglais", async () => {
    // Arrange
    const revise = { ...PIP_TAZO, dddEnVigueur: [{ voie: "IV", quantite: 12.5, unite: "g", effetDu: "2026-01-01" }] };

    // Act
    rendreRoute(CHEMIN, { pharmacie: new PharmacieMemoire([revise]), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Antimicrobials" })).toBeInTheDocument();
    expect(await screen.findByText(/PIP-TAZO — Piperacillin-tazobactam/)).toBeInTheDocument();
    expect(screen.getByText("IV: 12.5 g")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Remove PIP-TAZO from surveillance" })).toBeInTheDocument();
  });
});
