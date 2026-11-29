import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { DecisionMemoire, TYPES_CHIRURGIE } from "../../../test/DecisionMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Chirurgie } from "../../domaine/modele/Prophylaxie";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1948-03-14", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const HANCHE: Chirurgie = { id: "c-1", patientId: "p-1", type: TYPES_CHIRURGIE[0] ?? { code: "", libelles: {} },
  incisionLe: "2026-11-20T08:30:00", finLe: "2026-11-20T10:00:00", saisiePar: "Pharm. Ève Côté", estAnnulee: false,
  motifAnnulation: null, version: 0 };
const ANNULEE: Chirurgie = { ...HANCHE, id: "c-2", type: { code: "RETIRE", libelles: {} }, saisiePar: null, estAnnulee: true,
  motifAnnulation: "Saisie en double" };
const ANNULER = "Annuler — Prothèse totale de hanche du 20 nov. 2026, 08 h 30";

function decisionAvec(chirurgies: readonly Chirurgie[] = [HANCHE, ANNULEE]): DecisionMemoire {
  const decision = new DecisionMemoire();
  decision.chirurgies = [...chirurgies];
  return decision;
}

function rendre(decision = decisionAvec(), saisir = true) {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "decision.prophylaxie.lire", ...(saisir ? ["decision.prophylaxie.saisir"] : [])];
  return { decision, ...rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), decision, configuration }) };
}

function section(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Antibioprophylaxie chirurgicale" });
}

async function ouvrir(nom: string, decision = decisionAvec()) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(decision);
  await utilisateur.click(await within(await section()).findByRole("button", { name: nom }));
  return { utilisateur, ...rendu, modale: screen.getByRole("dialog") };
}

function enPanne(): DecisionMemoire {
  const decision = decisionAvec();
  decision.estEnPanne = true;
  return decision;
}

/** Chaque état de la section, atteint par l'utilisateur, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["cas de l'usager", async () => { const rendu = rendre(); await within(await section()).findByRole("table"); return rendu; }],
  ["aucun cas", async () => { const rendu = rendre(decisionAvec([])); await within(await section()).findByText("Aucun cas chirurgical."); return rendu; }],
  ["lecture en échec", async () => { const rendu = rendre(enPanne()); await within(await section()).findByRole("alert"); return rendu; }],
  ["modale de saisie", () => ouvrir("Saisir une chirurgie")],
  ["saisie refusée", async () => {
    const rendu = await ouvrir("Saisir une chirurgie");
    await rendu.utilisateur.click(within(rendu.modale).getByRole("button", { name: "Enregistrer la chirurgie" }));
    await within(rendu.modale).findByText("Choisissez un type de chirurgie de la liste.");
    return rendu;
  }],
  ["modale d'annulation", () => ouvrir(ANNULER)],
  ["conflit de version", async () => {
    const rendu = await ouvrir(ANNULER);
    rendu.decision.modifierChirurgieParAutrui("c-1");
    await rendu.utilisateur.type(within(rendu.modale).getByLabelText("Motif de l'annulation"), "Doublon");
    await rendu.utilisateur.click(within(rendu.modale).getByRole("button", { name: "Annuler la chirurgie" }));
    await within(rendu.modale).findByRole("button", { name: "Recharger la version courante" });
    return rendu;
  }],
];

describe("antibioprophylaxie de la fiche usager (VM-11, EF-28)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("écrit le type, les heures locales, l'état et l'auteur de chaque cas de l'usager", async () => {
    // Act
    rendre();

    // Assert
    const tableau = await within(await section()).findByRole("table", { name: "Cas chirurgicaux" });
    const lignes = within(tableau).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("Prothèse totale de hanche");
    expect(lignes[1]).toHaveTextContent("Saisi");
    expect(lignes[1]).toHaveTextContent("Pharm. Ève Côté");
    expect(lignes[2]).toHaveTextContent("RETIRE");
    expect(lignes[2]).toHaveTextContent("Annulé — Saisie en double");
    expect(lignes[2]).toHaveTextContent("Une autre personne");
  });

  it("ne propose ni saisie ni annulation sans la permission de saisir", async () => {
    // Act
    rendre(decisionAvec(), false);

    // Assert
    const region = await section();
    await within(region).findByRole("table");
    expect(within(region).queryByRole("button", { name: /Saisir|Annuler/u })).toBeNull();
  });

  it("saisit une chirurgie en modale, puis la liste la montre", async () => {
    // Arrange
    const { utilisateur, modale, decision } = await ouvrir("Saisir une chirurgie", decisionAvec([]));
    await utilisateur.selectOptions(within(modale).getByLabelText("Type de chirurgie"), "CESARIENNE");
    await utilisateur.type(within(modale).getByLabelText("Heure d'incision"), "2026-11-21T07:45");
    await utilisateur.type(within(modale).getByLabelText("Heure de fin de la chirurgie"), "2026-11-21T08:40");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la chirurgie" }));

    // Assert
    expect(await within(await section()).findByText("Césarienne")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).toBeNull();
    expect(decision.chirurgies[0]).toMatchObject({ patientId: "p-1", incisionLe: "2026-11-21T07:45", finLe: "2026-11-21T08:40" });
  });

  it("nomme le champ en erreur quand la fin ne suit pas l'incision", async () => {
    // Arrange
    const { utilisateur, modale } = await ouvrir("Saisir une chirurgie");
    await utilisateur.selectOptions(within(modale).getByLabelText("Type de chirurgie"), "ORTHO-PTH");
    await utilisateur.type(within(modale).getByLabelText("Heure d'incision"), "2026-11-21T07:45");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer la chirurgie" }));

    // Assert
    expect(await within(modale).findByLabelText("Heure de fin de la chirurgie")).toHaveAttribute("aria-invalid", "true");
  });

  it("annule un cas avec son motif, puis l'état l'écrit", async () => {
    // Arrange
    const { utilisateur, modale } = await ouvrir(ANNULER);
    await utilisateur.type(within(modale).getByLabelText("Motif de l'annulation"), "Mauvais usager");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la chirurgie" }));

    // Assert
    expect(await within(await section()).findByText("Annulé — Mauvais usager")).toBeInTheDocument();
  });

  it("recharge la version courante après un conflit, sans effacer le motif, puis annule", async () => {
    // Arrange
    const { utilisateur, modale, decision } = await ouvrir(ANNULER);
    decision.modifierChirurgieParAutrui("c-1");
    await utilisateur.type(within(modale).getByLabelText("Motif de l'annulation"), "Doublon");
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la chirurgie" }));
    await utilisateur.click(await within(modale).findByRole("button", { name: "Recharger la version courante" }));
    await within(modale).findByText(/version courante/i, { selector: "[role=status] p" });

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la chirurgie" }));

    // Assert
    expect(await within(await section()).findByText("Annulé — Doublon")).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture des types de chirurgie dans la modale de saisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(enPanne());
    const bouton = await within(await section()).findByRole("button", { name: "Saisir une chirurgie" });

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("refuse une annulation sans motif en nommant le champ", async () => {
    // Arrange
    const { utilisateur, modale } = await ouvrir(ANNULER);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la chirurgie" }));

    // Assert
    expect(await within(modale).findByText("Indiquez un motif de 1 à 500 caractères.")).toBeInTheDocument();
  });

  it("annonce l'échec de la relecture d'un cas disparu", async () => {
    // Arrange
    const { utilisateur, modale, decision } = await ouvrir(ANNULER);
    decision.modifierChirurgieParAutrui("c-1");
    await utilisateur.type(within(modale).getByLabelText("Motif de l'annulation"), "Doublon");
    await utilisateur.click(within(modale).getByRole("button", { name: "Annuler la chirurgie" }));
    decision.chirurgies = [];

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale).findByText("Ce cas chirurgical est introuvable.")).toBeInTheDocument();
  });
});
