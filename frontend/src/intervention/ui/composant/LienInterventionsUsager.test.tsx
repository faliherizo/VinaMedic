import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreAvecTraductions, rendreRoute } from "../../../test/rendu";
import { LienInterventionsUsager } from "./LienInterventionsUsager";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };

function configuration(permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return memoire;
}

describe("lien vers les interventions de l'usager (VM-12)", () => {
  it("ouvre la liste filtrée sur l'usager depuis sa fiche", async () => {
    // Act
    rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), configuration: configuration(["intervention.lire"]) });

    // Assert
    expect(await screen.findByRole("link", { name: "Interventions de l'usager" }))
      .toHaveAttribute("href", "/antibiogouvernance/interventions?patientId=p-1");
  });

  it("n'apparaît pas sans la permission de lire les interventions", async () => {
    // Act
    rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), configuration: configuration([]) });

    // Assert
    await screen.findByRole("heading", { level: 1 });
    expect(screen.queryByRole("link", { name: "Interventions de l'usager" })).not.toBeInTheDocument();
  });

  it("ne rend rien hors d'une route d'usager", () => {
    // Act
    const { container } = rendreAvecTraductions(<LienInterventionsUsager />);

    // Assert
    expect(container).toBeEmptyDOMElement();
  });
});
