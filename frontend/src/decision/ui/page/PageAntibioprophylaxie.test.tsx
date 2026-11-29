import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { DecisionMemoire, TYPES_CHIRURGIE } from "../../../test/DecisionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Chirurgie, ConformiteProphylaxie } from "../../domaine/modele/Prophylaxie";
import { periodeParDefaut } from "../../domaine/regle/prophylaxie";

const CHEMIN = "/antibiogouvernance/antibioprophylaxie";
const AUJOURDHUI = periodeParDefaut(new Date()).au;
const CAS: Chirurgie = { id: "c-1", patientId: "p-7", type: TYPES_CHIRURGIE[1] ?? { code: "", libelles: {} },
  incisionLe: `${AUJOURDHUI}T08:30:00`, finLe: `${AUJOURDHUI}T09:30:00`, saisiePar: "Pharm. Ève Côté", estAnnulee: false,
  motifAnnulation: null, version: 0 };
const ANCIEN: Chirurgie = { ...CAS, id: "c-2", incisionLe: "2020-01-10T08:30:00", finLe: "2020-01-10T09:30:00" };
const CONFORMITE: ConformiteProphylaxie = { du: "", au: "", chirurgies: 8, regles: [
  { regle: { id: "r-1", code: "MOMENT", libelles: { "fr-CA": "Moment de la prophylaxie" } }, strategie: "PROPHYLAXIE_MOMENT",
    jugees: 8, conformes: 7, nonConformes: 1, sansObjet: 0, tauxConformite: 87.5 },
  { regle: { id: "r-2", code: "CHOIX", libelles: {} }, strategie: "PROPHYLAXIE_CHOIX", jugees: 0, conformes: 0, nonConformes: 0,
    sansObjet: 8, tauxConformite: null }] };

function decisionAvec(conformite: ConformiteProphylaxie = CONFORMITE, chirurgies: readonly Chirurgie[] = [CAS, ANCIEN]): DecisionMemoire {
  const decision = new DecisionMemoire();
  decision.conformite = conformite;
  decision.chirurgies = [...chirurgies];
  return decision;
}

function rendre(decision = decisionAvec()) {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "decision.prophylaxie.lire"];
  return { decision, ...rendreRoute(CHEMIN, { decision, configuration }) };
}

function enPanne(): DecisionMemoire {
  const decision = decisionAvec();
  decision.estEnPanne = true;
  return decision;
}

/** Chaque état de l'écran pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["conformité et cas", async () => { const rendu = rendre(); await screen.findByRole("table", { name: /par règle/u }); return rendu; }],
  ["aucune règle, aucun cas", async () => {
    const rendu = rendre(decisionAvec({ ...CONFORMITE, chirurgies: 0, regles: [] }, []));
    await screen.findByText(/Aucune règle d'antibioprophylaxie/u);
    return rendu;
  }],
  ["lecture en échec", async () => { const rendu = rendre(enPanne()); await screen.findAllByRole("alert"); return rendu; }],
];

describe("écran de l'antibioprophylaxie (VM-11, EF-28)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("écrit le taux de conformité en texte, un tiret sans chirurgie jugée, et annonce le nombre de chirurgies", async () => {
    // Act
    rendre();

    // Assert
    const tableau = await screen.findByRole("table", { name: "Conformité de l'antibioprophylaxie par règle" });
    const lignes = within(tableau).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("Moment de la prophylaxie");
    expect(lignes[1]).toHaveTextContent("Antibioprophylaxie : moment avant l'incision");
    expect(lignes[1]?.textContent.replace(/\s/gu, " ")).toContain("87,5 %");
    expect(lignes[2]).toHaveTextContent("CHOIX");
    expect(lignes[2]).toHaveTextContent("—");
    expect(screen.getByRole("status")).toHaveTextContent("8 chirurgies dans la période.");
  });

  it("liste les cas des 30 derniers jours, chacun relié au dossier de son usager", async () => {
    // Act
    rendre();

    // Assert
    const lien = await screen.findByRole("link", { name: /Ouvrir le dossier de l'usager — Césarienne/u });
    expect(lien).toHaveAttribute("href", "/patients/p-7");
    expect(screen.getAllByRole("link", { name: /Ouvrir le dossier/u })).toHaveLength(1);
  });

  it("relit la conformité et les cas de la période choisie", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { decision } = rendre();
    await screen.findByRole("table", { name: /par règle/u });
    await utilisateur.clear(screen.getByLabelText("Du"));
    await utilisateur.type(screen.getByLabelText("Du"), "2020-01-01");
    await utilisateur.clear(screen.getByLabelText("Au"));
    await utilisateur.type(screen.getByLabelText("Au"), "2020-01-31");
    decision.chirurgies = [ANCIEN];

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la période" }));

    // Assert
    expect(await screen.findByRole("link", { name: /Césarienne/u })).toHaveAttribute("href", "/patients/p-7");
    expect(screen.getByLabelText("Du")).toHaveValue("2020-01-01");
  });

  it("propose le lien de l'écran dans la navigation avec la permission de lecture", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByRole("link", { name: "Antibioprophylaxie chirurgicale" })).toHaveAttribute("href", CHEMIN);
  });
});
