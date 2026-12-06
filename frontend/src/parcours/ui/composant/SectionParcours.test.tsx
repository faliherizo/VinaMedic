import { screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ParcoursMemoire } from "../../../test/ParcoursMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import { CLINIQUE_VIDE, type Sejour } from "../../domaine/modele/Parcours";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const HULL: Sejour = { id: "s-hull", installation: "HULL — Hôpital de Hull", numeroVisite: "V-1001", admisLe: "2026-11-02T08:30:00",
  sortiLe: "2026-11-05T11:30:00", uniteCourante: null, mouvements: [
    { unite: "URG — Urgence", debut: "2026-11-02T08:30:00", nature: "ADMISSION", annuleLe: null },
    { unite: "MED — Médecine", debut: "2026-11-03T10:00:00", nature: "TRANSFERT", annuleLe: "2026-11-03T11:00:00" },
    { unite: "URG — Urgence", debut: "2026-11-05T11:30:00", nature: "SORTIE", annuleLe: null },
  ], clinique: { medecin: { code: "M123", nom: "Marie Tremblay" }, specialite: { code: "MED", libelles: { "fr-CA": "Médecine interne" } },
    raison: { code: "XYZ", libelles: {} }, diagnostic: { code: "A41.9", libelle: "Sepsis" } } };
const GATINEAU: Sejour = { id: "s-gat", installation: "GAT — Hôpital de Gatineau", numeroVisite: "V-2002",
  admisLe: "2026-11-06T09:00:00", sortiLe: null, uniteCourante: "SI — Soins intensifs", mouvements: [
    { unite: "SI — Soins intensifs", debut: "2026-11-06T09:00:00", nature: "ADMISSION", annuleLe: null },
  ], clinique: CLINIQUE_VIDE };

function rendre(parcours: ParcoursMemoire) {
  return rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), parcours });
}

describe("SectionParcours", () => {
  it("présente les séjours des deux installations, leur provenance et les mouvements annulés (CA-1, CA-3)", async () => {
    // Act
    const { container } = rendre(new ParcoursMemoire({ "p-1": [GATINEAU, HULL] }));

    // Assert
    const hull = await screen.findByRole("article", { name: "HULL — Hôpital de Hull · visite V-1001" });
    expect(within(hull).getByText("Sorti")).toBeInTheDocument();
    expect(within(hull).getAllByRole("listitem")).toHaveLength(3);
    expect(within(hull).getByText(/annulé le/)).toBeInTheDocument();
    const gatineau = screen.getByRole("article", { name: "GAT — Hôpital de Gatineau · visite V-2002" });
    expect(within(gatineau).getByText("Présent : SI — Soins intensifs")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("présente comme annulé le séjour dont l'admission a été annulée par l'ADT (VM-20, A11)", async () => {
    // Arrange
    const annule: Sejour = { ...GATINEAU, uniteCourante: null, mouvements: [
      { unite: "SI — Soins intensifs", debut: "2026-11-06T09:00:00", nature: "ADMISSION", annuleLe: "2026-11-06T10:00:00" }] };

    // Act
    const { container } = rendre(new ParcoursMemoire({ "p-1": [annule] }));

    // Assert
    const carte = await screen.findByRole("article", { name: "GAT — Hôpital de Gatineau · visite V-2002" });
    expect(within(carte).getByText("Séjour annulé : son admission a été annulée par l'ADT (A11)")).toBeInTheDocument();
    expect(within(carte).queryByText("Sorti")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique l'absence de séjour visible", async () => {
    // Act
    rendre(new ParcoursMemoire());

    // Assert
    expect(await screen.findByText("Aucun séjour visible pour ce patient.")).toBeInTheDocument();
  });

  it("annonce un refus de lecture du parcours", async () => {
    // Arrange
    const parcours = new ParcoursMemoire();
    parcours.listerSejours = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendre(parcours);

    // Assert
    const section = await screen.findByRole("region", { name: "Parcours" });
    expect(await within(section).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("affiche le contexte clinique transmis, un code non traduit étant annoncé (ST-16 a)", async () => {
    // Act
    rendre(new ParcoursMemoire({ "p-1": [HULL, GATINEAU] }));

    // Assert
    const carte = await screen.findByRole("article", { name: "HULL — Hôpital de Hull · visite V-1001" });
    expect(within(carte).getByText("Marie Tremblay · M123")).toBeInTheDocument();
    expect(within(carte).getByText("Médecine interne")).toBeInTheDocument();
    expect(within(carte).getByText("Non traduit (XYZ)")).toBeInTheDocument();
    expect(within(carte).getByText("A41.9 — Sepsis")).toBeInTheDocument();
    expect(within(screen.getByRole("article", { name: "GAT — Hôpital de Gatineau · visite V-2002" })).queryByRole("term")).not.toBeInTheDocument();
  });
});
