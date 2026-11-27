import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ParcoursMemoire } from "../../../test/ParcoursMemoire";
import { rendreRoute } from "../../../test/rendu";

const LIGNE = { sejourIndex: "s-1", visiteIndex: "V-1001", sortiLe: "2026-11-05T10:00:00", patientId: "p-1", installationReadmission: "i-gat",
  readmisLe: "2026-11-17T08:00:00", joursEcart: 12 };
const RESULTAT = { sejoursIndex: 2, readmissions: 1, taux: 50, delaiJours: 30, page: 1, totalPages: 1, total: 1, elements: [LIGNE] };

function memoire(): ParcoursMemoire {
  const parcours = new ParcoursMemoire();
  parcours.installations = [{ id: "i-hull", code: "HULL", nom: "Hôpital de Hull" }, { id: "i-gat", code: "GATINEAU", nom: "Hôpital de Gatineau" }];
  return parcours;
}

async function calculer(parcours: ParcoursMemoire, delai?: string) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute("/parcours/readmissions", { parcours });
  await screen.findByRole("option", { name: "HULL — Hôpital de Hull" });
  await utilisateur.selectOptions(screen.getByLabelText("Installation"), "i-hull");
  await utilisateur.type(screen.getByLabelText("Sortie du"), "2026-11-01");
  await utilisateur.type(screen.getByLabelText("Sortie au"), "2026-11-30");
  if (delai !== undefined) {
    await utilisateur.clear(screen.getByLabelText(/Délai de réadmission/));
    await utilisateur.type(screen.getByLabelText(/Délai de réadmission/), delai);
  }
  await utilisateur.click(screen.getByRole("button", { name: "Calculer le taux" }));
  return rendu;
}

describe("PageReadmissions (ST-18, A.4.11, UI-68)", () => {
  it("présente le taux, les comptes et le détail des réadmissions, sans violation", async () => {
    // Arrange
    const parcours = memoire();
    parcours.readmissions = RESULTAT;

    // Act
    const { container } = await calculer(parcours);

    // Assert
    expect(await screen.findByText("Taux de réadmission : 50,00 %")).toBeInTheDocument();
    expect(screen.getByText("1 réadmission(s) dans les 30 jours, sur 2 séjour(s) sorti(s).")).toBeInTheDocument();
    expect(screen.getByRole("row", { name: /V-1001/ })).toHaveTextContent(/GATINEAU.*12 jours/);
    expect(parcours.demandesReadmissions.at(-1)).toMatchObject({ installationId: "i-hull", debut: "2026-11-01", fin: "2026-11-30", delaiJours: "30" });
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'absence de taux quand aucun séjour n'est sorti", async () => {
    // Act
    await calculer(memoire());

    // Assert
    expect(await screen.findByText("Aucun séjour sorti dans la période : aucun taux à calculer.")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("explique un délai refusé par le serveur", async () => {
    // Act
    await calculer(memoire(), "0");

    // Assert
    expect(await screen.findByText("Indiquez un délai de réadmission de 1 à 365 jours.")).toBeInTheDocument();
  });

  it("exige une installation avant de calculer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/parcours/readmissions", { parcours: memoire() });
    await screen.findByRole("option", { name: "HULL — Hôpital de Hull" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Calculer le taux" }));

    // Assert
    expect(screen.getByRole("alert")).toBeInTheDocument();
  });

  it("annonce une réadmission dans une installation hors de la portée, sans en révéler le lieu", async () => {
    // Arrange
    const parcours = memoire();
    parcours.readmissions = { ...RESULTAT, elements: [{ ...LIGNE, installationReadmission: null }] };

    // Act
    await calculer(parcours);

    // Assert
    expect(await screen.findByRole("row", { name: /V-1001/ })).toHaveTextContent(/Hors de votre portée.*12 jours/);
  });

  it("garde l'identifiant d'une installation inconnue de la liste", async () => {
    // Arrange
    const parcours = memoire();
    parcours.readmissions = { ...RESULTAT, elements: [{ ...LIGNE, installationReadmission: "i-inconnue" }] };

    // Act
    await calculer(parcours);

    // Assert
    expect(await screen.findByRole("row", { name: /V-1001/ })).toHaveTextContent("i-inconnue");
  });

  it("demande la page suivante du détail au serveur", async () => {
    // Arrange
    const parcours = memoire();
    parcours.readmissions = { ...RESULTAT, totalPages: 2 };
    await calculer(parcours);
    await screen.findByRole("row", { name: /V-1001/ });

    // Act
    await userEvent.setup().click(screen.getByRole("button", { name: /suivante/i }));

    // Assert
    expect(parcours.demandesReadmissions.at(-1)?.page).toBe(2);
  });

  it("signale l'échec de lecture des installations", async () => {
    // Arrange
    const parcours = memoire();
    vi.spyOn(parcours, "listerInstallations").mockRejectedValue(new Error("indisponible"));

    // Act
    rendreRoute("/parcours/readmissions", { parcours });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});
