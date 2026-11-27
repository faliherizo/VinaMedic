import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { LaboratoireMemoire } from "../../../test/LaboratoireMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/administration/laboratoire";
const SPECIMENS = { id: "k-spec", code: "type-specimen", libelles: { "fr-CA": "Types de spécimen", "en-CA": "Specimen types" } };
const ORGANISMES = { id: "k-org", code: "organisme", libelles: { "fr-CA": "Organismes" } };

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrir(laboratoire: LaboratoireMemoire, langue = "fr-CA", bouton = "Modifier les paramètres") {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute(CHEMIN, { laboratoire, langue });
  await utilisateur.click(await screen.findByRole("button", { name: bouton }));
  return { utilisateur, ...rendu };
}

describe("PageLaboratoire", () => {
  it("indique qu'aucun catalogue ni code n'est encore désigné", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { laboratoire: new LaboratoireMemoire([SPECIMENS]) });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Paramètres du laboratoire" })).toBeInTheDocument();
    expect(await screen.findAllByRole("definition")).toHaveLength(3);
    expect(screen.getAllByText("Aucun")).toHaveLength(3);
    expect(await violations(container)).toEqual([]);
  });

  it("affiche les catalogues désignés et les codes d'observation", async () => {
    // Arrange
    const laboratoire = new LaboratoireMemoire([SPECIMENS, ORGANISMES]);
    laboratoire.designation = { catalogueSpecimensId: "k-spec", catalogueOrganismesId: "k-org",
      codesObservationOrganisme: ["11475-1", "ORG"] };

    // Act
    rendreRoute(CHEMIN, { laboratoire });

    // Assert
    expect(await screen.findByText("type-specimen — Types de spécimen")).toBeInTheDocument();
    expect(screen.getByText("organisme — Organismes")).toBeInTheDocument();
    expect(screen.getByText("11475-1, ORG")).toBeInTheDocument();
  });

  it("désigne les catalogues et les codes dans la modale", async () => {
    // Arrange
    const laboratoire = new LaboratoireMemoire([SPECIMENS, ORGANISMES]);
    const { utilisateur, container } = await ouvrir(laboratoire);
    expect(await violations(container)).toEqual([]);
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des types de spécimen"), "type-specimen — Types de spécimen");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des organismes"), "organisme — Organismes");
    await utilisateur.type(within(modale()).getByLabelText("Codes d'observation d'organisme (OBX-3)"), "11475-1, ORG");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(laboratoire.designation).toEqual({ catalogueSpecimensId: "k-spec", catalogueOrganismesId: "k-org",
      codesObservationOrganisme: ["11475-1", "ORG"] });
    expect(await screen.findByText("11475-1, ORG")).toBeInTheDocument();
  });

  it("préremplit la modale et retire une désignation", async () => {
    // Arrange
    const laboratoire = new LaboratoireMemoire([SPECIMENS, ORGANISMES]);
    laboratoire.designation = { catalogueSpecimensId: "k-spec", catalogueOrganismesId: "k-org", codesObservationOrganisme: ["ORG"] };
    const { utilisateur } = await ouvrir(laboratoire);
    expect(within(modale()).getByLabelText("Catalogue des types de spécimen")).toHaveValue("k-spec");
    expect(within(modale()).getByLabelText("Codes d'observation d'organisme (OBX-3)")).toHaveValue("ORG");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des organismes"), "Aucun");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    await waitFor(() => { expect(laboratoire.designation.catalogueOrganismesId).toBeNull(); });
  });

  it("explique des codes refusés par le serveur sous le champ", async () => {
    // Arrange
    const { utilisateur, container } = await ouvrir(new LaboratoireMemoire([SPECIMENS]));
    await utilisateur.type(within(modale()).getByLabelText("Codes d'observation d'organisme (OBX-3)"), "ORG ORG");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer les paramètres" }));

    // Assert
    const champ = within(modale()).getByLabelText("Codes d'observation d'organisme (OBX-3)");
    await waitFor(() => { expect(champ).toHaveAttribute("aria-invalid", "true"); });
    expect(champ).toHaveAccessibleDescription(/au plus 20 codes distincts/);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus de lecture des paramètres", async () => {
    // Arrange
    const laboratoire = new LaboratoireMemoire();
    laboratoire.lireParametres = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendreRoute(CHEMIN, { laboratoire });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("présente l'écran en anglais avec les libellés anglais des catalogues", async () => {
    // Arrange
    const laboratoire = new LaboratoireMemoire([SPECIMENS]);
    laboratoire.designation = { catalogueSpecimensId: "k-spec", catalogueOrganismesId: null, codesObservationOrganisme: [] };

    // Act
    await ouvrir(laboratoire, "en-CA", "Edit settings");

    // Assert
    expect(within(modale()).getByRole("heading", { name: "Laboratory settings" })).toBeInTheDocument();
    expect(screen.getAllByText("type-specimen — Specimen types").length).toBeGreaterThan(0);
  });
});
