import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MicrobiologieMemoire } from "../../../test/MicrobiologieMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Antibiogramme, Sensibilite, VersionAntibiogramme } from "../../domaine/modele/Antibiogramme";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const PTZ = { code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" } };
const VAN = { code: "VANCO", abreviation: null, libelles: { "fr-CA": "Vancomycine" } };
const MEM = { code: "MERO", abreviation: "MEM", libelles: { "fr-CA": "Méropénem" } };
const MRSA = { id: "o-mrsa", code: "MRSA", libelles: { "fr-CA": "SARM", "en-CA": "MRSA" } };
const ECOLI = { id: "o-ecoli", code: "ECOLI", libelles: { "fr-CA": "Escherichia coli" } };

function ligne(antimicrobien: Sensibilite["antimicrobien"], interpretation: Sensibilite["interpretation"], valeur: string | null): Sensibilite {
  return { antimicrobien, interpretation, valeur, unite: valeur === null ? null : "mg/L", methode: valeur === null ? null : "MIC" };
}

const PRELIMINAIRE: VersionAntibiogramme = { numero: 1, statut: "PRELIMINAIRE", organisme: MRSA, typeSpecimenId: "t-sang", sejourId: null,
  preleveLe: "2026-11-02T07:00:00", recuLe: "2026-11-02T13:00:00Z", sensibilites: [ligne(PTZ, "S", "<=8")] };
const FINALE: VersionAntibiogramme = { ...PRELIMINAIRE, numero: 2, statut: "FINAL", recuLe: "2026-11-03T13:00:00Z",
  sensibilites: [ligne(PTZ, "S", "<=0.5"), ligne(VAN, "I", "=1"), ligne(MEM, "R", ">=16")] };
const ISOLAT_1: Antibiogramme = { id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [PRELIMINAIRE, FINALE] };
const ISOLAT_2: Antibiogramme = { id: "a-2", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "2", versions: [
  { ...PRELIMINAIRE, organisme: ECOLI, statut: "CORRIGE", sensibilites: [ligne(MEM, "S", null)] }] };
const AUTRE_CULTURE: Antibiogramme = { ...ISOLAT_2, id: "a-3", resultatId: "r-2", identifiantSource: "L-2" };

function configuration(permissions: readonly string[] = [...TOUTES_PERMISSIONS, "microbiologie.lire"]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = permissions;
  return memoire;
}

function rendre(microbiologie = new MicrobiologieMemoire({ "p-1": [ISOLAT_1, ISOLAT_2, AUTRE_CULTURE] }), langue = "fr-CA") {
  return rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), microbiologie, configuration: configuration(), langue });
}

function section(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Antibiogrammes" });
}

function enAttente(): MicrobiologieMemoire {
  const microbiologie = new MicrobiologieMemoire();
  microbiologie.listerAntibiogrammes = () => new Promise(() => undefined);
  return microbiologie;
}

function inconnu(): MicrobiologieMemoire {
  const microbiologie = new MicrobiologieMemoire();
  microbiologie.patientsInconnus.add("p-1");
  return microbiologie;
}

async function deplier(): Promise<{ container: HTMLElement }> {
  const rendu = rendre();
  await userEvent.setup().click(await screen.findByText("Versions antérieures de l'isolat 1 — SARM (1)"));
  return rendu;
}

/** Chaque état de la section (CA-10), atteint comme l'utilisateur l'atteint, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["chargement", async () => { const rendu = rendre(enAttente()); await within(await section()).findByRole("status"); return rendu; }],
  ["vide", async () => { const rendu = rendre(new MicrobiologieMemoire()); await screen.findByText("Aucun antibiogramme reçu."); return rendu; }],
  ["tableau", async () => { const rendu = rendre(); await screen.findAllByRole("table"); return rendu; }],
  ["versions dépliées", deplier],
  ["erreur 404", async () => { const rendu = rendre(inconnu()); await within(await section()).findByRole("alert"); return rendu; }],
];

describe("SectionAntibiogrammes", () => {
  it.each(ETATS)("ne présente aucune violation axe-core dans l'état « %s » (CA-10)", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const releve = await violations(container);

    // Assert
    expect(releve).toEqual([]);
  });

  it("dresse, par culture, le tableau antibiotique × isolat de la version courante, l'interprétation doublée d'un texte (CA-10)", async () => {
    // Act
    rendre();

    // Assert
    const tableau = await screen.findByRole("table", { name: /culture L-1/ });
    expect(within(tableau).getByRole("columnheader", { name: /SARM.*Isolat 1.*Final · version 2 de 2/ })).toBeInTheDocument();
    expect(within(tableau).getByRole("columnheader", { name: /Escherichia coli.*Isolat 2.*Corrigé · version 1 de 1/ })).toBeInTheDocument();
    expect(within(tableau).getAllByText("S — Sensible")).toHaveLength(2);
    expect(within(tableau).getByText("≤ 0,5 mg/L · MIC")).toBeInTheDocument();
    expect(within(tableau).getByText("I — Intermédiaire")).toBeInTheDocument();
    expect(within(tableau).getAllByText("R — Résistant")).toHaveLength(1);
    expect(within(tableau).getAllByText("Non testé")).toHaveLength(2);
    expect(within(tableau).getByTitle("Pipéracilline-tazobactam")).toHaveTextContent("PTZ");
    expect(within(tableau).getByTitle("Vancomycine")).toHaveTextContent("VANCO");
  });

  it("présente chaque culture dans sa région défilante, nommée et focalisable", async () => {
    // Act
    rendre();

    // Assert
    const regions = await screen.findAllByRole("region", { name: /Antibiogramme de la culture/ });
    expect(regions).toHaveLength(2);
    expect(regions[1]).toHaveAttribute("tabindex", "0");
    expect(screen.getByRole("heading", { name: "Culture L-2" })).toBeInTheDocument();
  });

  it("garde les versions antérieures intactes et consultables une fois dépliées (CA-3, CA-10)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    const resume = await screen.findByText("Versions antérieures de l'isolat 1 — SARM (1)");

    // Act
    await utilisateur.click(resume);

    // Assert
    const details = resume.closest("details");
    expect(details).toHaveAttribute("open");
    expect(within(details as HTMLElement).getByText(/^Version 1 · Préliminaire · SARM · reçue le/)).toBeInTheDocument();
    expect(within(details as HTMLElement).getByText("PTZ (Pipéracilline-tazobactam) · S — Sensible · ≤ 8 mg/L · MIC")).toBeInTheDocument();
  });

  it("ne propose de versions antérieures que pour un isolat qui en a", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findAllByText(/^Versions antérieures/)).toHaveLength(1);
  });

  it("nomme par son code un organisme sans libellé, et annonce celui retiré du catalogue", async () => {
    // Arrange
    const sansLibelle = { ...ISOLAT_2, versions: [{ ...PRELIMINAIRE, organisme: { id: "o-x", code: "XYZ", libelles: {} } }] };
    const retire = { ...ISOLAT_1, id: "a-9", versions: [{ ...FINALE, organisme: { id: "o-retire", code: null, libelles: {} } }] };

    // Act
    rendre(new MicrobiologieMemoire({ "p-1": [retire, sansLibelle] }));

    // Assert
    const tableau = await screen.findByRole("table", { name: /culture L-1/ });
    expect(within(tableau).getByRole("columnheader", { name: /^XYZ/ })).toBeInTheDocument();
    expect(within(tableau).getByRole("columnheader", { name: /^Organisme retiré du catalogue/ })).toBeInTheDocument();
  });

  it("annonce l'absence d'antibiogramme", async () => {
    // Act
    rendre(new MicrobiologieMemoire());

    // Assert
    expect(await within(await section()).findByText("Aucun antibiogramme reçu.")).toBeInTheDocument();
  });

  it("annonce un usager introuvable par le motif traduit", async () => {
    // Act
    rendre(inconnu());

    // Assert
    expect(await within(await section()).findByRole("alert")).toHaveTextContent("Cet usager est introuvable.");
  });

  it("s'écrit en anglais, nombres et interprétations compris (en-CA)", async () => {
    // Act
    rendre(undefined, "en-CA");

    // Assert
    const tableau = await screen.findByRole("table", { name: /culture L-1/ });
    expect(within(tableau).getByRole("columnheader", { name: /MRSA.*Isolate 1.*Final · version 2 of 2/ })).toBeInTheDocument();
    expect(within(tableau).getAllByText("S — Susceptible")).toHaveLength(2);
    expect(within(tableau).getByText("≤ 0.5 mg/L · MIC")).toBeInTheDocument();
    expect(within(tableau).getByText("R — Resistant")).toBeInTheDocument();
    expect(within(tableau).getByTitle("Piperacillin-tazobactam")).toBeInTheDocument();
  });

  it("n'est pas proposée sans la permission microbiologie.lire", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire({ "p-1": [ISOLAT_1] });

    // Act
    rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), microbiologie, configuration: configuration(TOUTES_PERMISSIONS) });

    // Assert
    expect(await screen.findByRole("region", { name: "Parcours" })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Antibiogrammes" })).not.toBeInTheDocument();
    expect(microbiologie.demandes).toEqual([]);
  });

  it("pagine côté serveur : la page suivante est demandée à l'API", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const onze = Array.from({ length: 11 }, (_inutile, rang) => ({ ...ISOLAT_2, id: `a-${String(rang)}`, resultatId: `r-${String(rang)}` }));
    const microbiologie = new MicrobiologieMemoire({ "p-1": onze });
    rendre(microbiologie);
    const pagination = within(await section()).findByRole("navigation", { name: "Pagination" });

    // Act
    await utilisateur.click(within(await pagination).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByText("Page 2 sur 2")).toBeInTheDocument();
    expect(microbiologie.demandes).toEqual([{ patient: "p-1", page: 1 }, { patient: "p-1", page: 2 }]);
  });
});
