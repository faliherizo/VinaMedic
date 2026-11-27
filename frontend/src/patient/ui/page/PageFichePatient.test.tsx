import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";

const FICHE = {
  id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE" as const,
  identifiants: [
    { id: "i-1", typeIdentifiantId: "t-nas", valeurMasquee: "••••••286" },
    { id: "i-2", typeIdentifiantId: "t-retire", valeurMasquee: "•••23" },
  ],
  sexeId: "s-f" as string | null,
};

function patients(): PatientMemoire {
  return new PatientMemoire([FICHE, { ...FICHE, id: "p-2", identifiants: [], sexeId: null }], { "i-1": "046454286" },
    [{ id: "t-nas", libelles: { "fr-CA": "NAS", "en-CA": "SIN" } }]);
}

describe("PageFichePatient", () => {
  it("affiche les identifiants masqués avec le libellé configuré par le tenant", async () => {
    // Act
    const { container } = rendreRoute("/patients/p-1", { patients: patients() });

    // Assert
    expect(await screen.findByText("Jeanne Tremblay")).toBeInTheDocument();
    expect(await screen.findByText("NAS")).toBeInTheDocument();
    expect(screen.getByText("••••••286")).toBeInTheDocument();
    expect(screen.getByText("Type d'identifiant retiré")).toBeInTheDocument();
    expect(screen.queryByText("046454286")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("affiche le sexe libellé d'après le catalogue désigné (ST-13 bis)", async () => {
    // Arrange
    const memoire = patients();
    memoire.parametres = { catalogueSexesId: "k-s", catalogues: [], sexes: [{ id: "s-f", code: "F", libelles: { "fr-CA": "Féminin" },
      estEnVigueur: true }] };

    // Act
    rendreRoute("/patients/p-1", { patients: memoire });

    // Assert
    expect(await screen.findByText("Sexe : F — Féminin")).toBeInTheDocument();
  });

  it("indique un sexe non renseigné", async () => {
    // Act
    rendreRoute("/patients/p-2", { patients: patients() });

    // Assert
    expect(await screen.findByText("Sexe : non renseigné")).toBeInTheDocument();
  });

  it("démasque après saisie du motif et le transmet", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const memoire = patients();
    rendreRoute("/patients/p-1", { patients: memoire });
    await utilisateur.click(await screen.findByRole("button", { name: "Afficher NAS" }));
    const modale = screen.getByRole("dialog", { name: "Afficher l'identifiant NAS" });
    await utilisateur.type(within(modale).getByLabelText("Motif de la consultation"), "Revue d'antibiothérapie");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Afficher la valeur" }));

    // Assert
    expect(await within(modale).findByText("046454286")).toBeInTheDocument();
    expect(memoire.demasquages).toEqual([{ patient: "p-1", identifiant: "i-1", motif: "Revue d'antibiothérapie" }]);
  });

  it("explique qu'un motif est requis et reste accessible dans cet état", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/patients/p-1", { patients: patients() });
    await utilisateur.click(await screen.findByRole("button", { name: "Afficher NAS" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la valeur" }));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(screen.getByLabelText("Motif de la consultation")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByLabelText("Motif de la consultation")).toHaveAccessibleDescription("Indiquez le motif de la consultation.");
    expect(await violations(container)).toEqual([]);
  });

  it("oublie la valeur à la fermeture de la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/patients/p-1", { patients: patients() });
    await utilisateur.click(await screen.findByRole("button", { name: "Afficher NAS" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce un patient introuvable", async () => {
    // Act
    rendreRoute("/patients/inconnu", { patients: patients() });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Ce patient est introuvable.");
  });

  it("indique l'absence d'identifiant", async () => {
    // Act
    rendreRoute("/patients/p-2", { patients: patients() });

    // Assert
    expect(await screen.findByText("Aucun identifiant enregistré.")).toBeInTheDocument();
  });

  it("affiche le libellé anglais du type quand l'interface est en anglais", async () => {
    // Act
    rendreRoute("/patients/p-1", { patients: patients(), langue: "en-CA" });

    // Assert
    expect(await screen.findByRole("button", { name: "Show SIN" })).toBeInTheDocument();
  });

  it("affiche les identifiants même quand le référentiel des types est indisponible", async () => {
    // Arrange
    const memoire = patients();
    memoire.libellesTypes = () => Promise.reject(new Error("indisponible"));

    // Act
    rendreRoute("/patients/p-1", { patients: memoire });

    // Assert
    expect(await screen.findByText("••••••286")).toBeInTheDocument();
    expect(screen.getAllByText("Type d'identifiant retiré")).toHaveLength(2);
  });
});
