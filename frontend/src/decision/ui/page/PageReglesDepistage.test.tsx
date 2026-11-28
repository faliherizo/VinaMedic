import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { DecisionMemoire } from "../../../test/DecisionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { RegleDepistage, VersionRegle } from "../../domaine/modele/Decision";

const CHEMIN = "/administration/regles-depistage";
const APPROUVEE: VersionRegle = {
  numero: 1, strategie: "DUREE_DEPASSEE", parametres: { classesAtc: "J01DH", dureeMaxJours: "7" }, priorite: "URGENTE",
  effetDu: "2026-01-02", suggestion: { "fr-CA": "Réévaluer", "en-CA": "Reassess" }, delaiRearmementJours: 7, estActive: true,
  statut: "APPROUVEE", redigePar: "Pharm. Rédacteur", decidePar: null, motifRefus: null, estEnVigueur: true,
};
const BROUILLON: VersionRegle = { ...APPROUVEE, numero: 2, parametres: { dureeMaxJours: "5" }, statut: "BROUILLON", estEnVigueur: false,
  redigePar: null };
const REFUSEE: VersionRegle = { ...APPROUVEE, numero: 2, statut: "REFUSEE", estEnVigueur: false, motifRefus: "Seuil trop bas",
  decidePar: "Dre Alice Tremblay" };
const DUREE: RegleDepistage = { id: "r-1", code: "DUREE", libelles: { "fr-CA": "Durée des carbapénèmes" }, version: 1,
  versions: [APPROUVEE, BROUILLON] };

function superutilisateur(permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

const TOUTES = ["decision.regles.administrer", "decision.regles.approuver"];

function rendre(decision = new DecisionMemoire([], [DUREE]), permissions: readonly string[] = TOUTES) {
  return { decision, ...rendreRoute(CHEMIN, { decision, configuration: superutilisateur(permissions) }) };
}

async function ouvrir(nom: string, decision = new DecisionMemoire([], [DUREE])) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(decision);
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function enPanne(): DecisionMemoire {
  const decision = new DecisionMemoire([], [DUREE]);
  decision.estEnPanne = true;
  return decision;
}

async function choisirDuree(utilisateur: ReturnType<typeof userEvent.setup>): Promise<void> {
  await utilisateur.selectOptions(within(modale()).getByLabelText("Stratégie"), "DUREE_DEPASSEE");
}

const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["liste", async () => { const rendu = rendre(); await screen.findAllByRole("table"); return rendu; }],
  ["liste vide", async () => { const rendu = rendre(new DecisionMemoire()); await screen.findByText(/Aucune règle/); return rendu; }],
  ["lecture en échec", async () => { const rendu = rendre(enPanne()); await screen.findByRole("alert"); return rendu; }],
  ["modale de création", () => ouvrir("Nouvelle règle")],
  ["stratégie manquante", async () => {
    const rendu = await ouvrir("Nouvelle règle");
    await rendu.utilisateur.type(within(modale()).getByLabelText("Code"), "DUREE-2");
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le brouillon" }));
    await within(modale()).findByText("Choisissez une stratégie de dépistage.");
    return rendu;
  }],
  ["paramètre refusé", async () => {
    const rendu = await ouvrir("Nouvelle règle");
    await rendu.utilisateur.type(within(modale()).getByLabelText("Code"), "DUREE-2");
    await choisirDuree(rendu.utilisateur);
    await rendu.utilisateur.type(within(modale()).getByLabelText("Durée maximale (jours) (obligatoire)"), "120");
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le brouillon" }));
    await within(modale()).findByText(/hors des bornes permises/);
    return rendu;
  }],
  ["modale de nouvelle version", () => ouvrir("Nouvelle version — DUREE")],
  ["modale d'approbation", () => ouvrir("Approuver la version 2 — DUREE")],
  ["modale de refus", () => ouvrir("Refuser la version 2 — DUREE")],
];

describe("écran des règles de dépistage (VM-10, EF-23)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("présente les versions, leur statut écrit, la version en vigueur et les personnes nommées", async () => {
    // Act
    rendre(new DecisionMemoire([], [{ ...DUREE, versions: [APPROUVEE, REFUSEE] }]));

    // Assert
    const tableau = await screen.findByRole("table", { name: "Versions de la règle DUREE" });
    expect(within(tableau).getByText("En vigueur")).toBeInTheDocument();
    expect(within(tableau).getAllByText("classesAtc = J01DH ; dureeMaxJours = 7")).toHaveLength(2);
    expect(within(tableau).getByText(/Motif du refus : Seuil trop bas/)).toBeInTheDocument();
    expect(within(tableau).getByText("Dre Alice Tremblay")).toBeInTheDocument();
    expect(within(tableau).getByText("Une autre personne")).toBeInTheDocument();
  });

  it("crée une règle et son brouillon avec les paramètres de la stratégie choisie", async () => {
    // Arrange
    const { utilisateur, decision } = await ouvrir("Nouvelle règle", new DecisionMemoire());
    await utilisateur.type(within(modale()).getByLabelText("Code"), "DUREE-2");
    await utilisateur.type(within(modale()).getByLabelText("Nom (français)"), "Durée");
    await choisirDuree(utilisateur);
    await utilisateur.type(within(modale()).getByLabelText("Durée maximale (jours) (obligatoire)"), "10");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Priorité"), "URGENTE");
    await utilisateur.type(within(modale()).getByLabelText("Date d'effet"), "2026-12-01");
    await utilisateur.type(within(modale()).getByLabelText("Suggestion (français)"), "Réévaluer");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    await waitFor(() => { expect(decision.regles).toHaveLength(1); });
    expect(decision.regles[0]?.versions[0]?.parametres).toEqual({ dureeMaxJours: "10" });
  });

  it("rédige une nouvelle version partant de la dernière, sur la version lue", async () => {
    // Arrange
    const decision = new DecisionMemoire([], [{ ...DUREE, versions: [APPROUVEE] }]);
    const { utilisateur } = await ouvrir("Nouvelle version — DUREE", decision);
    const duree = within(modale()).getByLabelText("Durée maximale (jours) (obligatoire)");
    await utilisateur.clear(duree);
    await utilisateur.type(duree, "5");
    await utilisateur.type(within(modale()).getByLabelText("Date d'effet"), "2026-12-01");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    await waitFor(() => { expect(decision.regles[0]?.versions).toHaveLength(2); });
    expect(decision.regles[0]?.versions[1]?.parametres).toEqual({ dureeMaxJours: "5" });
  });

  it("approuve un brouillon", async () => {
    // Arrange
    const { utilisateur, decision } = await ouvrir("Approuver la version 2 — DUREE");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Approuver la version" }));

    // Assert
    await waitFor(() => { expect(decision.regles[0]?.versions[1]?.statut).toBe("APPROUVEE"); });
  });

  it("dit pourquoi l'auteur du brouillon ne peut pas l'approuver", async () => {
    // Arrange
    const decision = new DecisionMemoire([], [DUREE]);
    decision.estAuteurDesBrouillons = true;
    const { utilisateur } = await ouvrir("Approuver la version 2 — DUREE", decision);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Approuver la version" }));

    // Assert
    expect(await within(modale()).findByText(/une autre personne doit l'approuver/)).toBeInTheDocument();
  });

  it("refuse un brouillon avec son motif", async () => {
    // Arrange
    const { utilisateur, decision } = await ouvrir("Refuser la version 2 — DUREE");
    await utilisateur.type(within(modale()).getByLabelText("Motif du refus"), "Seuil trop bas");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Refuser la version" }));

    // Assert
    await waitFor(() => { expect(decision.regles[0]?.versions[1]?.motifRefus).toBe("Seuil trop bas"); });
  });

  it("nomme l'auteur d'une version dépassée puis recharge la version courante de la règle", async () => {
    // Arrange
    const decision = new DecisionMemoire([], [{ ...DUREE, version: 4 }]);
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { decision, configuration: superutilisateur(TOUTES) });
    await utilisateur.click(await screen.findByRole("button", { name: "Refuser la version 2 — DUREE" }));
    decision.regles = decision.regles.map((regle) => ({ ...regle, version: 5 }));
    await utilisateur.type(within(modale()).getByLabelText("Motif du refus"), "non");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Refuser la version" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => { expect(within(modale()).queryByRole("button", { name: "Recharger la version courante" })).not.toBeInTheDocument(); });
  });

  it("annonce l'échec de la lecture des règles", async () => {
    // Act
    rendre(enPanne());

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("nomme sous son champ la stratégie manquante", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouvelle règle", new DecisionMemoire());
    await utilisateur.type(within(modale()).getByLabelText("Code"), "DUREE-2");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez une stratégie de dépistage.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Stratégie")).toHaveAttribute("aria-invalid", "true");
  });

  it("nomme l'auteur d'une règle modifiée pendant la rédaction puis recharge, suggestion vide reprise telle quelle", async () => {
    // Arrange
    const decision = new DecisionMemoire([], [{ ...DUREE, versions: [{ ...APPROUVEE, suggestion: {} }] }]);
    const { utilisateur } = await ouvrir("Nouvelle version — DUREE", decision);
    decision.regles = decision.regles.map((regle) => ({ ...regle, version: 7 }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le brouillon" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    await waitFor(() => { expect(within(modale()).queryByRole("button", { name: "Recharger la version courante" })).not.toBeInTheDocument(); });
    expect(within(modale()).getByLabelText("Suggestion (français)")).toHaveValue("");
    expect(within(modale()).getByLabelText("Suggestion (anglais, facultatif)")).toHaveValue("");
  });

  it("ne propose ni rédaction ni décision sans les permissions", async () => {
    // Act
    rendre(new DecisionMemoire([], [DUREE]), ["decision.regles.approuver"]);

    // Assert
    await screen.findAllByRole("table");
    expect(screen.queryByRole("button", { name: "Nouvelle règle" })).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Approuver la version 2 — DUREE" })).toBeInTheDocument();
  });
});
