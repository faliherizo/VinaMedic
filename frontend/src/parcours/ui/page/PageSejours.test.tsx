import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ParcoursMemoire } from "../../../test/ParcoursMemoire";
import { rendreRoute } from "../../../test/rendu";
import { CLINIQUE_VIDE, type SejourListe } from "../../domaine/modele/Parcours";

const SEJOUR: SejourListe = { id: "s-1", patientId: "p-1", numeroVisite: "V-1001", admisLe: "2026-11-02T08:00:00", sortiLe: null,
  dureeJours: 17, clinique: { medecin: { code: "M123", nom: "Marie Tremblay" }, specialite: { code: "MED", libelles: { "fr-CA": "Médecine" } },
    raison: { code: "XYZ", libelles: {} }, diagnostic: null }, profil: { sexe: "F", age: 86 } };
const SANS_PROFIL: SejourListe = { ...SEJOUR, id: "s-2", patientId: "p-2", profil: { sexe: null, age: null } };

function memoire(...sejours: SejourListe[]): ParcoursMemoire {
  const parcours = new ParcoursMemoire();
  parcours.installations = [{ id: "i-hull", code: "HULL", nom: "Hôpital de Hull" }];
  parcours.liste = sejours;
  return parcours;
}

async function rechercher(parcours: ParcoursMemoire, champs: Readonly<Record<string, string>> = {}) {
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute("/parcours/sejours", { parcours });
  await screen.findByRole("option", { name: "HULL — Hôpital de Hull" });
  await utilisateur.selectOptions(screen.getByLabelText("Installation"), "i-hull");
  await utilisateur.type(screen.getByLabelText("Admission à partir du"), "2026-10-01");
  await utilisateur.type(screen.getByLabelText("Admission jusqu'au (inclus)"), "2026-11-30");
  for (const [libelle, valeur] of Object.entries(champs)) await utilisateur.type(screen.getByLabelText(libelle), valeur);
  await utilisateur.selectOptions(screen.getByLabelText("Trier par"), "-duree");
  await utilisateur.click(screen.getByRole("button", { name: "Afficher les séjours" }));
  return { utilisateur, ...rendu };
}

describe("PageSejours (ST-16 a)", () => {
  it("liste les séjours de l'installation avec leur contexte clinique et un lien vers la fiche", async () => {
    // Act
    const { container } = await rechercher(memoire(SEJOUR));

    // Assert
    const tableau = await screen.findByRole("table", { name: "Séjours de l'installation" });
    expect(within(tableau).getByText("17 jours (en cours)")).toBeInTheDocument();
    expect(within(tableau).getByRole("cell", { name: "Médecine" })).toBeInTheDocument();
    expect(within(tableau).getByRole("cell", { name: "Non traduit (XYZ)" })).toBeInTheDocument();
    expect(within(tableau).getByRole("cell", { name: "Marie Tremblay (M123)" })).toBeInTheDocument();
    expect(within(tableau).getByRole("link", { name: "Fiche du patient" })).toHaveAttribute("href", "/patients/p-1");
    expect(screen.getByText("1 séjour trouvé.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("transmet les critères saisis, tri compris", async () => {
    // Arrange
    const parcours = memoire(SEJOUR);

    // Act
    await rechercher(parcours, { "Durée minimale (jours)": "5", "Code de spécialité": "MED" });

    // Assert
    await screen.findByRole("table", { name: "Séjours de l'installation" });
    expect(parcours.demandes.at(-1)).toEqual({ installationId: "i-hull", debut: "2026-10-01", fin: "2026-11-30", specialite: "MED",
      medecin: "", dureeMin: "5", dureeMax: "", sexe: "", ageMin: "", ageMax: "", raison: "", tri: "-duree", page: 1 });
  });

  it("transmet le sexe et les âges, et affiche le profil à l'admission (ST-20)", async () => {
    // Arrange
    const parcours = memoire(SEJOUR, SANS_PROFIL);

    // Act
    await rechercher(parcours, { "Code de sexe": "F", "Âge minimal à l'admission (ans)": "65", "Âge maximal à l'admission (ans)": "90" });

    // Assert
    const tableau = await screen.findByRole("table", { name: "Séjours de l'installation" });
    expect(within(tableau).getByRole("cell", { name: "86 ans" })).toBeInTheDocument();
    expect(within(tableau).getByRole("cell", { name: "F" })).toBeInTheDocument();
    expect(within(tableau).getAllByRole("cell", { name: "—" })).toHaveLength(2);
    expect(parcours.demandes.at(-1)).toMatchObject({ sexe: "F", ageMin: "65", ageMax: "90" });
  });

  it("transmet la raison d'admission saisie et propose son tri (VM-19, EF-17)", async () => {
    // Arrange
    const parcours = memoire(SEJOUR);

    // Act
    await rechercher(parcours, { "Raison d'admission (code)": "PNEU" });

    // Assert
    await screen.findByRole("table", { name: "Séjours de l'installation" });
    expect(parcours.demandes.at(-1)).toMatchObject({ raison: "PNEU" });
    expect(screen.getByRole("option", { name: "Raison d'admission (Z → A)" })).toHaveValue("-raison");
  });

  it("explique des durées incohérentes", async () => {
    // Act
    const { container } = await rechercher(memoire(SEJOUR), { "Durée minimale (jours)": "9", "Durée maximale (jours)": "2" });

    // Assert
    expect(await screen.findByText("Indiquez des durées positives, la durée minimale au plus égale à la durée maximale.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("indique l'absence de séjour", async () => {
    // Act
    await rechercher(memoire());

    // Assert
    expect(await screen.findByText("Aucun séjour ne correspond à ces critères.")).toBeInTheDocument();
  });

  it("exige une installation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/parcours/sejours", { parcours: memoire() });
    await screen.findByLabelText("Installation");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher les séjours" }));

    // Assert
    expect(screen.getByRole("alert")).toHaveTextContent("Choisissez une installation.");
  });

  it("pagine les séjours", async () => {
    // Arrange
    const nombreux = Array.from({ length: 12 }, (_, rang) => ({ ...SEJOUR, id: `s-${String(rang)}`, clinique: CLINIQUE_VIDE }));
    const { utilisateur } = await rechercher(memoire(...nombreux));
    await screen.findByRole("table", { name: "Séjours de l'installation" });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByText("Page 2 sur 2")).toBeInTheDocument();
    expect(within(screen.getByRole("table", { name: "Séjours de l'installation" })).getAllByRole("row")).toHaveLength(3);
  });

  it("signale l'échec de lecture des installations", async () => {
    // Arrange
    const parcours = memoire();
    parcours.listerInstallations = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute("/parcours/sejours", { parcours });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("affiche un séjour terminé sans contexte clinique", async () => {
    // Act
    await rechercher(memoire({ ...SEJOUR, sortiLe: "2026-11-05T08:00:00", dureeJours: 3, clinique: CLINIQUE_VIDE }));

    // Assert
    const tableau = await screen.findByRole("table", { name: "Séjours de l'installation" });
    expect(within(tableau).getByRole("cell", { name: "3 jours" })).toBeInTheDocument();
    expect(within(tableau).getAllByRole("cell", { name: "—" })).toHaveLength(3);
  });

  it("revient au tri par défaut pour une valeur de tri inconnue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const parcours = memoire(SEJOUR);
    rendreRoute("/parcours/sejours", { parcours });
    await screen.findByRole("option", { name: "HULL — Hôpital de Hull" });
    await utilisateur.selectOptions(screen.getByLabelText("Installation"), "i-hull");
    const tri = screen.getByLabelText("Trier par");
    tri.append(new Option("Inconnu", "inconnu"));
    await utilisateur.selectOptions(tri, "inconnu");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher les séjours" }));

    // Assert
    await screen.findByRole("table", { name: "Séjours de l'installation" });
    expect(parcours.demandes.at(-1)?.tri).toBe("-admission");
  });
});
