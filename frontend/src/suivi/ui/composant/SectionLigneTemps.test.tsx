import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import { FENETRE_PRECEDENTE, SuiviMemoire } from "../../../test/SuiviMemoire";
import type { Analyse, Antibiotique, Culture, LigneTemps, SejourLigneTemps } from "../../domaine/modele/LigneTemps";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1948-03-14", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const SEJOUR: SejourLigneTemps = { id: "j-1", admisLe: "2026-10-30T09:00:00", jourAdmission: "2026-10-30", sortiLe: "2026-11-12T10:00:00",
  jourSortie: "2026-11-12" };
const PIPERACILLINE: Antibiotique = { antimicrobien: { id: null, code: "PIP-TAZO", abreviation: "PTZ",
  libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" } }, voie: "IV", debut: "2026-11-01",
fin: "2026-11-04", commenceAvant: true, continueApres: false, jours: [
  { jour: "2026-11-01", nombre: 3, quantiteTotale: 13.5, unite: "G" }, { jour: "2026-11-02", nombre: 1, quantiteTotale: 4.5, unite: "G" },
  { jour: "2026-11-04", nombre: 3, quantiteTotale: 13.5, unite: "G" }] };
const VANCOMYCINE: Antibiotique = { antimicrobien: { id: null, code: "VANCO", abreviation: null, libelles: {} }, voie: "IV",
  debut: "2026-11-13", fin: "2026-11-14", commenceAvant: false, continueApres: true, jours: [
    { jour: "2026-11-13", nombre: 2, quantiteTotale: 2, unite: "G" }, { jour: "2026-11-14", nombre: 2, quantiteTotale: 2, unite: "G" }] };
const CULTURE: Culture = { resultatId: "r-1", specimen: { id: "s-1", code: "HEMOC", abreviation: null, libelles: { "fr-CA": "Hémoculture" } },
  preleveLe: "2026-11-03T08:00:00", jourPrelevement: "2026-11-03", versions: [
    { numero: 1, statut: "PRELIMINAIRE", recuLe: "2026-11-04T03:30:00Z", jourReception: "2026-11-03", organismes: [] },
    { numero: 2, statut: "FINAL", recuLe: "2026-11-05T15:00:00Z", jourReception: "2026-11-05",
      organismes: [{ id: "o-1", code: "SAUR", abreviation: null, libelles: { "fr-CA": "Staphylococcus aureus" } }] }],
  isolats: [{ organisme: { id: "o-1", code: "SAUR", abreviation: null, libelles: { "fr-CA": "Staphylococcus aureus" } }, statut: "FINAL",
    version: 1, sensibilites: [{ antimicrobien: { id: null, code: "VANCO", abreviation: null, libelles: { "fr-CA": "Vancomycine" } },
      interpretation: "S" }, { antimicrobien: { id: null, code: "CEFAZ", abreviation: null, libelles: {} }, interpretation: "R" }] }] };
const CULTURE_SANS_NOM: Culture = { ...CULTURE, resultatId: "r-2", specimen: { id: "s-9", code: null, abreviation: null, libelles: {} },
  jourPrelevement: "2026-11-08", preleveLe: "2026-11-08T08:00:00", isolats: [], versions: [{ numero: 1, statut: "CORRIGE",
    recuLe: "2026-11-09T15:00:00Z", jourReception: "2026-11-09", organismes: [{ id: "o-9", code: null, abreviation: null, libelles: {} }] }] };
const CRP: Analyse = { analyse: { id: "a-1", code: "CRP", abreviation: null, libelles: { "fr-CA": "Protéine C réactive" } }, mesures: [
  { resultatId: "b-1", preleveLe: "2026-11-02T07:00:00", jour: "2026-11-02", valeur: "182", nombre: 182, unite: "mg/L", statut: "FINAL" },
  { resultatId: "b-2", preleveLe: "2026-11-06T07:00:00", jour: "2026-11-06", valeur: "<5", nombre: 5, unite: "mg/L", statut: "PRELIMINAIRE" }] };
const RETIREE: Analyse = { analyse: { id: null, code: null, abreviation: null, libelles: {} }, mesures: [
  { resultatId: "b-3", preleveLe: "2026-11-06T09:00:00", jour: "2026-11-06", valeur: "3", nombre: 3, unite: null, statut: "FINAL" }] };

type Contenu = Omit<LigneTemps, "du" | "au" | "patientId">;
const COMPLET: Contenu = { sejours: [SEJOUR], antibiotiques: [PIPERACILLINE, VANCOMYCINE], cultures: [CULTURE, CULTURE_SANS_NOM],
  analyses: [CRP, RETIREE] };
const PARTIEL: Contenu = { sejours: [], antibiotiques: [PIPERACILLINE], cultures: [], analyses: [] };

function configuration(permissions: readonly string[] = [...TOUTES_PERMISSIONS, "suivi.ligne-temps.lire"]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = permissions;
  return memoire;
}

function rendre(suivi = new SuiviMemoire({ "p-1": COMPLET }), options: { langue?: string; permissions?: readonly string[] } = {}) {
  return rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), suivi, configuration: configuration(options.permissions),
    langue: options.langue ?? "fr-CA" });
}

function section(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Ligne du temps" });
}

function enAttente(): SuiviMemoire {
  const suivi = new SuiviMemoire();
  suivi.consulterLigneTemps = () => new Promise(() => undefined);
  return suivi;
}

function inconnu(): SuiviMemoire {
  const suivi = new SuiviMemoire();
  suivi.patientsInconnus.add("p-1");
  return suivi;
}

function tableauDesJours(): Promise<HTMLElement> {
  return screen.findByRole("table", { name: /Ligne du temps jour par jour/ });
}

function ligneDuJour(tableau: HTMLElement, jour: string): HTMLElement {
  return within(tableau).getByRole("rowheader", { name: jour }).closest("tr") as HTMLElement;
}

/** Chaque état de la section (CA-8), atteint comme l'utilisateur l'atteint, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["chargement", async () => { const rendu = rendre(enAttente()); await within(await section()).findByRole("status"); return rendu; }],
  ["vide", async () => { const rendu = rendre(new SuiviMemoire()); await screen.findByText(/Aucun antibiotique, aucune culture/); return rendu; }],
  ["partiel", async () => { const rendu = rendre(new SuiviMemoire({ "p-1": PARTIEL })); await tableauDesJours(); return rendu; }],
  ["complet", async () => { const rendu = rendre(); await tableauDesJours(); return rendu; }],
  ["erreur 404", async () => { const rendu = rendre(inconnu()); await within(await section()).findByRole("alert"); return rendu; }],
];

describe("SectionLigneTemps", () => {
  it.each(ETATS)("ne présente aucune violation axe-core dans l'état « %s » (CA-8)", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const releve = await violations(container);

    // Assert
    expect(releve).toEqual([]);
  });

  it("dresse le graphique : un jour par colonne, une ligne par famille, chaque case écrite (CA-1, CA-3)", async () => {
    // Act
    rendre();

    // Assert
    const graphique = await screen.findByRole("table", { name: /un jour par colonne/ });
    expect(within(graphique).getAllByRole("columnheader")).toHaveLength(15);
    expect(within(graphique).getByRole("rowheader", { name: "Séjour (admission le 30 oct.)" })).toBeInTheDocument();
    const ptz = within(graphique).getByRole("rowheader", { name: "PTZ IV" }).closest("tr") as HTMLElement;
    expect(within(ptz).getAllByRole("cell").map((cellule) => cellule.textContent)).toEqual(["3", "1", "0", "3", "", "", "", "", "", "",
      "", "", "", ""]);
    expect(within(graphique).getByRole("rowheader", { name: "PTZ IV" })).toHaveAttribute("title", "Pipéracilline-tazobactam IV");
    expect(within(graphique).getByRole("rowheader", { name: "VANCO IV" })).toBeInTheDocument();
    const culture = within(graphique).getByRole("rowheader", { name: "Culture — Hémoculture" }).closest("tr") as HTMLElement;
    expect(within(culture).getAllByRole("cell")[2]).toHaveTextContent("Pr · P");
    expect(within(culture).getAllByRole("cell")[4]).toHaveTextContent("F");
    expect(within(graphique).getByRole("rowheader", { name: "Culture — spécimen non nommé" })).toBeInTheDocument();
    const crp = within(graphique).getByRole("rowheader", { name: "Protéine C réactive" }).closest("tr") as HTMLElement;
    expect(within(crp).getAllByRole("cell")[1]).toHaveTextContent("182");
    expect(within(graphique).getByRole("rowheader", { name: "Analyse retirée du catalogue" })).toBeInTheDocument();
  });

  it("écrit chaque jour en toutes lettres dans le tableau, alternative complète du graphique (CA-8)", async () => {
    // Act
    rendre();

    // Assert
    const tableau = await tableauDesJours();
    expect(ligneDuJour(tableau, "dimanche 1 novembre 2026")).toHaveTextContent(
      "Pipéracilline-tazobactam IV : 3 doses, 13,5 G (commencé avant la période)");
    expect(ligneDuJour(tableau, "lundi 2 novembre 2026")).toHaveTextContent("Pipéracilline-tazobactam IV : 1 dose, 4,5 G");
    expect(ligneDuJour(tableau, "mardi 3 novembre 2026")).toHaveTextContent("aucune dose ce jour (traitement poursuivi)");
    expect(ligneDuJour(tableau, "mardi 3 novembre 2026")).toHaveTextContent("Culture prélevée (Hémoculture)");
    expect(ligneDuJour(tableau, "mardi 3 novembre 2026")).toHaveTextContent("Culture (Hémoculture) : résultat préliminaire reçu — aucun organisme");
    expect(ligneDuJour(tableau, "mercredi 4 novembre 2026")).toHaveTextContent("(fin)");
    expect(ligneDuJour(tableau, "jeudi 5 novembre 2026")).toHaveTextContent(
      "Culture (Hémoculture) : résultat final reçu — Staphylococcus aureus");
    expect(ligneDuJour(tableau, "jeudi 5 novembre 2026")).toHaveTextContent(
      "Antibiogramme de Staphylococcus aureus : S — Vancomycine ; R — CEFAZ");
    expect(ligneDuJour(tableau, "vendredi 6 novembre 2026")).toHaveTextContent("Protéine C réactive : < 5 mg/L (résultat préliminaire)");
    expect(ligneDuJour(tableau, "vendredi 6 novembre 2026")).toHaveTextContent("Analyse retirée du catalogue : 3 (résultat final)");
    expect(ligneDuJour(tableau, "lundi 9 novembre 2026")).toHaveTextContent(
      "Culture (spécimen non nommé) : résultat corrigé reçu — organisme non nommé");
    expect(ligneDuJour(tableau, "jeudi 12 novembre 2026")).toHaveTextContent("Sortie");
    expect(ligneDuJour(tableau, "vendredi 13 novembre 2026")).toHaveTextContent("VANCO IV : 2 doses, 2 G (début)");
    expect(ligneDuJour(tableau, "samedi 14 novembre 2026")).toHaveTextContent("(se poursuit après la période)");
    expect(within(ligneDuJour(tableau, "samedi 14 novembre 2026")).getAllByRole("cell")[0]).toHaveTextContent("—");
  });

  it("présente graphique et tableau dans des régions défilantes, nommées et focalisables", async () => {
    // Act
    rendre();

    // Assert
    await tableauDesJours();
    const regions = screen.getAllByRole("region", { name: /Ligne du temps (du|jour par jour)/ });
    expect(regions).toHaveLength(2);
    expect(regions.map((region) => region.getAttribute("tabindex"))).toEqual(["0", "0"]);
  });

  it("demande la période précédente, de même longueur, et l'annonce", async () => {
    // Arrange
    const suivi = new SuiviMemoire({ "p-1": COMPLET });
    const utilisateur = userEvent.setup();
    rendre(suivi);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Période précédente" }));

    // Assert
    expect(await screen.findByText("Du dimanche 18 octobre 2026 au samedi 31 octobre 2026")).toBeInTheDocument();
    expect(suivi.demandes.at(-1)).toEqual({ patient: "p-1", fenetre: FENETRE_PRECEDENTE });
    expect(await screen.findByText(/Aucun antibiotique, aucune culture/)).toBeInTheDocument();
  });

  it("garde la navigation, le focus et l'annonce en changeant de période (2.4.3)", async () => {
    // Arrange
    const suivi = new SuiviMemoire({ "p-1": COMPLET });
    const lire = suivi.consulterLigneTemps.bind(suivi);
    let liberer: () => void = () => undefined;
    suivi.consulterLigneTemps = (patient, fenetre) => fenetre === null ? lire(patient, fenetre)
      : new Promise((resoudre) => { liberer = () => { void lire(patient, fenetre).then(resoudre); }; });
    const utilisateur = userEvent.setup();
    rendre(suivi);
    const suivante = await screen.findByRole("button", { name: "Période suivante" });
    const annonce = screen.getByText("Du dimanche 1 novembre 2026 au samedi 14 novembre 2026");

    // Act
    await utilisateur.click(suivante);

    // Assert
    expect(suivante).toHaveFocus();
    expect(screen.getByText("Du dimanche 1 novembre 2026 au samedi 14 novembre 2026")).toBe(annonce);
    liberer();
    expect(await screen.findByText("Du dimanche 15 novembre 2026 au samedi 28 novembre 2026")).toBe(annonce);
    expect(screen.getByRole("button", { name: "Période suivante" })).toBe(suivante);
    expect(suivante).toHaveFocus();
  });

  it("demande la période suivante", async () => {
    // Arrange
    const suivi = new SuiviMemoire({ "p-1": COMPLET });
    const utilisateur = userEvent.setup();
    rendre(suivi);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Période suivante" }));

    // Assert
    expect(await screen.findByText("Du dimanche 15 novembre 2026 au samedi 28 novembre 2026")).toBeInTheDocument();
  });

  it("parle anglais en en-CA", async () => {
    // Act
    rendre(new SuiviMemoire({ "p-1": COMPLET }), { langue: "en-CA" });

    // Assert
    const tableau = await screen.findByRole("table", { name: /Day-by-day timeline/ });
    expect(within(tableau).getAllByRole("columnheader").map((entete) => entete.textContent)).toEqual(["Day", "Stay", "Antibiotics",
      "Cultures", "Monitored tests"]);
    expect(tableau).toHaveTextContent("Piperacillin-tazobactam IV: 3 doses");
  });

  it("annonce l'usager introuvable", async () => {
    // Act
    rendre(inconnu());

    // Assert
    expect(await within(await section()).findByRole("alert")).toHaveTextContent("Cet usager est introuvable.");
  });

  it("n'offre pas la section sans la permission de lire la ligne du temps", async () => {
    // Act
    rendre(new SuiviMemoire({ "p-1": COMPLET }), { permissions: [...TOUTES_PERMISSIONS] });

    // Assert
    expect(await screen.findByRole("heading", { name: /Tremblay/ })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Ligne du temps" })).not.toBeInTheDocument();
  });
});
