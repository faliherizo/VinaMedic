import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { ConsommationMemoire } from "../../../test/ConsommationMemoire";
import { ANTIBIOGRAMME_PRELEVE_LE_2_NOVEMBRE as ANTIBIOGRAMME, INFECTION_P2 } from "../../../test/donneesConsommation";
import { MicrobiologieMemoire } from "../../../test/MicrobiologieMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const PERMISSIONS = [...TOUTES_PERMISSIONS, "consommation.usager.lire"];

interface Options {
  readonly consommation?: ConsommationMemoire;
  readonly permissions?: readonly string[];
  readonly microbiologie?: MicrobiologieMemoire;
  readonly langue?: string;
}

function rendre({ consommation = new ConsommationMemoire(undefined, undefined, { "p-1": INFECTION_P2 }), permissions = PERMISSIONS,
  microbiologie = new MicrobiologieMemoire(), langue = "fr-CA" }: Options = {}) {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = permissions;
  return { consommation, ...rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), consommation, microbiologie, configuration,
    langue }) };
}

function section(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Antibiotiques avant et pendant l'infection" });
}

async function demander(episodeLe: string, jours: { readonly avant?: string; readonly pendant?: string } = {}): Promise<void> {
  const utilisateur = userEvent.setup();
  const zone = await section();
  if (episodeLe !== "") await utilisateur.type(within(zone).getByLabelText("Date de l'épisode infectieux"), episodeLe);
  await utilisateur.clear(within(zone).getByLabelText("Jours avant l'épisode"));
  await utilisateur.type(within(zone).getByLabelText("Jours avant l'épisode"), jours.avant ?? "5");
  await utilisateur.clear(within(zone).getByLabelText("Jours de traitement, à partir de l'épisode"));
  await utilisateur.type(within(zone).getByLabelText("Jours de traitement, à partir de l'épisode"), jours.pendant ?? "3");
  await utilisateur.click(within(zone).getByRole("button", { name: "Afficher les antibiotiques" }));
}

function enAttente(): ConsommationMemoire {
  const consommation = new ConsommationMemoire();
  consommation.lireAntibiotiquesInfection = () => new Promise(() => undefined);
  return consommation;
}

function inconnu(): ConsommationMemoire {
  const consommation = new ConsommationMemoire();
  consommation.patientsInconnus.add("p-1");
  return consommation;
}

function cellules(rangee: HTMLElement): string[] {
  return within(rangee).getAllByRole("cell").map((cellule) => cellule.textContent);
}

/** Chaque état de la section (CA-9), atteint comme l'utilisateur l'atteint, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["formulaire", async () => { const rendu = rendre(); await section(); return rendu; }],
  ["raccourcis de prélèvement", async () => {
    const rendu = rendre({ permissions: [...PERMISSIONS, "microbiologie.lire"], microbiologie: new MicrobiologieMemoire({ "p-1": [ANTIBIOGRAMME] }) });
    await screen.findByRole("button", { name: "Prélèvement du 2 novembre 2026" }); return rendu;
  }],
  ["erreur de saisie", async () => { const rendu = rendre(); await demander("", { avant: "0" }); await screen.findByText(/^Saisissez la date/); return rendu; }],
  ["chargement", async () => { const rendu = rendre({ consommation: enAttente() }); await demander("2026-07-06"); await within(await section()).findByRole("status"); return rendu; }],
  ["résultats", async () => { const rendu = rendre(); await demander("2026-07-06"); await screen.findAllByRole("table"); return rendu; }],
  ["fenêtres vides", async () => {
    const rendu = rendre({ consommation: new ConsommationMemoire() }); await demander("2026-07-06"); await screen.findAllByText(/^Aucun antibiotique/);
    return rendu;
  }],
  ["usager introuvable", async () => { const rendu = rendre({ consommation: inconnu() }); await demander("2026-07-06"); await within(await section()).findByRole("alert"); return rendu; }],
];

describe("SectionAntibiotiquesInfection", () => {
  it.each(ETATS)("ne présente aucune violation axe-core dans l'état « %s » (CA-9)", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const releve = await violations(container);

    // Assert
    expect(releve).toEqual([]);
  });

  it("propose 30 jours avant l'épisode et 14 jours de traitement, modifiables", async () => {
    // Act
    rendre();

    // Assert
    const zone = await section();
    expect(within(zone).getByLabelText("Jours avant l'épisode")).toHaveValue(30);
    expect(within(zone).getByLabelText("Jours de traitement, à partir de l'épisode")).toHaveValue(14);
  });

  it("présente, par fenêtre, sa période, son LOT en légende et les molécules reçues (CA-6, jeu de référence P2)", async () => {
    // Arrange
    const { consommation } = rendre();

    // Act
    await demander("2026-07-06");

    // Assert
    const avant = await screen.findByRole("table", { name: "Avant l'infection : antibiotiques reçus du 1 juillet 2026 au 5 juillet 2026 — LOT de la fenêtre : 1 jour" });
    expect(cellules(within(avant).getByRole("rowheader", { name: "AMX — Amoxicilline" }).closest("tr") as HTMLElement))
      .toEqual(["1", "2", "2,00", "0", "3 juillet 2026", "3 juillet 2026", "PO"]);
    const pendant = screen.getByRole("table", { name: /^Pendant le traitement : .* du 6 juillet 2026 au 8 juillet 2026 — LOT de la fenêtre : 3 jours$/ });
    expect(cellules(within(pendant).getByRole("rowheader", { name: "AMX — Amoxicilline" }).closest("tr") as HTMLElement).slice(0, 3))
      .toEqual(["2", "2", "1,67"]);
    expect(cellules(within(pendant).getByRole("rowheader", { name: "PTZ — Pipéracilline-tazobactam" }).closest("tr") as HTMLElement)[2]).toBe("0,29");
    expect(within(pendant).getByRole("rowheader", { name: "FOS — Fosfomycine" }).closest("tr"))
      .toHaveTextContent("Non calculable : aucune administration avec DDD");
    expect(screen.getByRole("heading", { name: "Avant l'infection, du 1 juillet 2026 au 5 juillet 2026" })).toBeInTheDocument();
    expect(consommation.lectures).toEqual([{ patient: "p-1", fenetre: { episodeLe: "2026-07-06", joursAvant: 5, joursPendant: 3 } }]);
  });

  it("refuse avant tout appel une date absente et des durées hors bornes, en disant quoi corriger", async () => {
    // Arrange
    const { consommation } = rendre();

    // Act
    await demander("", { avant: "0", pendant: "400" });

    // Assert
    const zone = await section();
    expect(within(zone).getByLabelText("Date de l'épisode infectieux")).toHaveAccessibleDescription(/Saisissez la date au format AAAA-MM-JJ\.$/);
    expect(within(zone).getByLabelText("Jours avant l'épisode")).toHaveAttribute("aria-invalid", "true");
    expect(within(zone).getByLabelText("Jours de traitement, à partir de l'épisode"))
      .toHaveAccessibleDescription("Nombre entier de 1 à 365. Saisissez un nombre entier de jours, de 1 à 365.");
    expect(consommation.lectures).toEqual([]);
  });

  it("propose les dates de prélèvement des antibiogrammes de l'usager comme date de l'épisode (microbiologie.lire)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ permissions: [...PERMISSIONS, "microbiologie.lire"], microbiologie: new MicrobiologieMemoire({ "p-1": [ANTIBIOGRAMME] }) });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Prélèvement du 2 novembre 2026" }));

    // Assert
    expect(within(await section()).getByLabelText("Date de l'épisode infectieux")).toHaveValue("2026-11-02");
  });

  it("ne propose aucun raccourci ni ne lit les antibiogrammes sans la permission microbiologie.lire", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire({ "p-1": [ANTIBIOGRAMME] });

    // Act
    rendre({ microbiologie });

    // Assert
    const zone = await section();
    expect(within(zone).queryByRole("group", { name: /Dates de prélèvement/ })).not.toBeInTheDocument();
    expect(microbiologie.demandes).toEqual([]);
  });

  it("annonce un usager introuvable par le motif traduit", async () => {
    // Arrange
    rendre({ consommation: inconnu() });

    // Act
    await demander("2026-07-06");

    // Assert
    expect(await within(await section()).findByRole("alert")).toHaveTextContent("Cet usager est introuvable.");
  });

  it("s'écrit en anglais (en-CA)", async () => {
    // Arrange
    rendre({ langue: "en-CA" });
    const utilisateur = userEvent.setup();
    const zone = await screen.findByRole("region", { name: "Antibiotics before and during the infection" });
    await utilisateur.type(within(zone).getByLabelText("Date of the infectious episode"), "2026-07-06");

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: "Show the antibiotics" }));

    // Assert
    expect(await screen.findByRole("table", { name: /^During the treatment: antibiotics received from July 6, 2026 to July 8, 2026 — LOT of the window: 3 days$/ }))
      .toHaveTextContent("1.67");
  });

  it("n'est pas proposée sans la permission consommation.usager.lire", async () => {
    // Arrange
    const consommation = new ConsommationMemoire();

    // Act
    rendre({ consommation, permissions: TOUTES_PERMISSIONS });

    // Assert
    expect(await screen.findByRole("region", { name: "Parcours" })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Antibiotiques avant et pendant l'infection" })).not.toBeInTheDocument();
  });
});
