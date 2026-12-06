import { screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { DecisionMemoire } from "../../../test/DecisionMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Alerte } from "../../domaine/modele/Decision";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const DUREE: Alerte = {
  id: "a-1", patientId: "p-1", regle: { id: "r-1", code: "DUREE", libelles: { "fr-CA": "Durée des carbapénèmes" } },
  strategie: "DUREE_DEPASSEE", nature: "ALERTE", priorite: { code: "URGENTE", rang: 1 }, etat: "NOUVELLE", estNouvelleDuJour: true,
  reporteeAu: null, motif: { code: "decision.motif.duree-depassee", arguments: { molecule: "MERO", jours: "9", seuil: "7" } },
  suggestion: { "fr-CA": "Réévaluer la poursuite" }, constateLe: "2026-11-28T10:00:00Z", version: 0,
  lieu: { installationCode: "HBC", uniteNom: "Soins intensifs" },
};
const REPORTEE: Alerte = { ...DUREE, id: "a-2", regle: { id: "r-2", code: "DOSE", libelles: { "fr-CA": "Dose de méropénem" } },
  etat: "REPORTEE", estNouvelleDuJour: false, reporteeAu: "2026-12-05" };
const TRAITEE: Alerte = { ...DUREE, id: "a-3", regle: { id: "r-3", code: "VOIE", libelles: { "fr-CA": "Passage à la voie orale" } },
  etat: "TRAITEE", estNouvelleDuJour: false };
const AUTRE_USAGER: Alerte = { ...DUREE, id: "a-4", patientId: "p-2",
  regle: { id: "r-4", code: "SPECTRE", libelles: { "fr-CA": "Spectre élargi" } } };

function configuration(permissions: readonly string[] = ["decision.alertes.lire"]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return memoire;
}

function rendre(decision = new DecisionMemoire([DUREE, REPORTEE, TRAITEE, AUTRE_USAGER]), permissions?: readonly string[]) {
  return rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), decision, configuration: configuration(permissions) });
}

function enPanne(): DecisionMemoire {
  const decision = new DecisionMemoire([DUREE]);
  decision.estEnPanne = true;
  return decision;
}

async function section(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Alertes ouvertes de l'usager" });
}

/** Chaque état de la section, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["alertes ouvertes", async () => { const rendu = rendre(); await within(await section()).findByRole("table"); return rendu; }],
  ["aucune alerte ouverte", async () => {
    const rendu = rendre(new DecisionMemoire([TRAITEE])); await within(await section()).findByText(/Aucune alerte ouverte/); return rendu;
  }],
  ["lecture en échec", async () => { const rendu = rendre(enPanne()); await within(await section()).findByRole("alert"); return rendu; }],
];

describe("alertes ouvertes sur la fiche de l'usager (VM-27, EF-11)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("montre les seules alertes ouvertes de l'usager, avec priorité, règle, motif et état, et en annonce le nombre", async () => {
    // Act
    rendre();

    // Assert
    const zone = await section();
    const tableau = await within(zone).findByRole("table");
    expect(within(tableau).getAllByRole("row")).toHaveLength(3);
    expect(within(tableau).getByText("Durée des carbapénèmes")).toBeInTheDocument();
    expect(within(tableau).getByText("Dose de méropénem")).toBeInTheDocument();
    expect(within(tableau).getAllByText("1 — Urgente")).toHaveLength(2);
    expect(within(tableau).getAllByText("MERO administré depuis 9 jours (seuil : 7 jours).")).toHaveLength(2);
    expect(within(tableau).getByText(/Reportée jusqu'au 5 décembre 2026/)).toBeInTheDocument();
    expect(within(tableau).queryByText("Passage à la voie orale")).not.toBeInTheDocument();
    expect(within(tableau).queryByText("Spectre élargi")).not.toBeInTheDocument();
    expect(within(zone).getByText("2 alertes ouvertes.")).toHaveAttribute("role", "status");
  });

  it("ouvre la liste des alertes filtrée sur l'usager", async () => {
    // Act
    rendre();

    // Assert
    expect(await within(await section()).findByRole("link", { name: "Toutes les alertes de l'usager" }))
      .toHaveAttribute("href", "/antibiogouvernance/alertes?patientId=p-1");
  });

  it("dit qu'aucune alerte n'est ouverte, sans tableau", async () => {
    // Act
    rendre(new DecisionMemoire([TRAITEE, AUTRE_USAGER]));

    // Assert
    const zone = await section();
    expect(await within(zone).findByText("Aucune alerte ouverte pour cet usager.")).toHaveAttribute("role", "status");
    expect(within(zone).queryByRole("table")).not.toBeInTheDocument();
  });

  it("annonce l'échec de la lecture", async () => {
    // Act
    rendre(enPanne());

    // Assert
    expect(await within(await section()).findByRole("alert")).toBeInTheDocument();
  });

  it("n'apparaît pas sans la permission de lire les alertes", async () => {
    // Act
    rendre(undefined, []);

    // Assert
    await screen.findByRole("heading", { level: 1 });
    expect(screen.queryByRole("region", { name: "Alertes ouvertes de l'usager" })).not.toBeInTheDocument();
  });
});
