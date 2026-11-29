import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { DecisionMemoire } from "../../../test/DecisionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Alerte } from "../../domaine/modele/Decision";

const CHEMIN = "/antibiogouvernance/alertes";
const DUREE: Alerte = {
  id: "a-1", patientId: "p-1", regle: { id: "r-1", code: "DUREE", libelles: { "fr-CA": "Durée des carbapénèmes", "en-CA": "Carbapenem duration" } },
  strategie: "DUREE_DEPASSEE", nature: "ALERTE", priorite: { code: "URGENTE", rang: 1 }, etat: "NOUVELLE", estNouvelleDuJour: true,
  reporteeAu: null, motif: { code: "decision.motif.duree-depassee", arguments: { molecule: "MERO", jours: "9", seuil: "7" } },
  suggestion: { "fr-CA": "Réévaluer la poursuite", "en-CA": "Reassess" }, constateLe: "2026-11-28T10:00:00Z", version: 0,
};
const DOSE: Alerte = {
  ...DUREE, id: "a-2", patientId: "p-2", regle: { id: "r-2", code: "DOSE", libelles: { "fr-CA": "Dose de méropénem" } },
  strategie: "PRESCRIPTION_HORS_PARAMETRES", nature: "AVERTISSEMENT", priorite: { code: "FAIBLE", rang: 2 }, etat: "REPORTEE",
  estNouvelleDuJour: false, reporteeAu: "2026-12-05",
  motif: { code: "decision.motif.prescription-hors-parametres", arguments: { parametre: "doseMax", molecule: "MERO", dose: "4", seuil: "2", unite: "G" } },
};

function pharmacien(traiter = true): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "decision.alertes.lire", ...(traiter ? ["decision.alertes.traiter"] : [])];
  return configuration;
}

function rendre(decision = new DecisionMemoire([DUREE, DOSE]), langue = "fr-CA", traiter = true) {
  return { decision, ...rendreRoute(CHEMIN, { decision, langue, configuration: pharmacien(traiter) }) };
}

async function ouvrir(nom: string, decision = new DecisionMemoire([DUREE, DOSE])) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(decision);
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function enPanne(): DecisionMemoire {
  const decision = new DecisionMemoire([DUREE]);
  decision.estEnPanne = true;
  return decision;
}

/** Chaque état de l'écran, atteint par l'utilisateur, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["liste", async () => { const rendu = rendre(); await screen.findByRole("table"); return rendu; }],
  ["liste vide", async () => { const rendu = rendre(new DecisionMemoire()); await screen.findByText(/Aucune alerte/); return rendu; }],
  ["lecture en échec", async () => { const rendu = rendre(enPanne()); await screen.findAllByRole("alert"); return rendu; }],
  ["modale de vue", () => ouvrir("Marquer vue — Durée des carbapénèmes")],
  ["modale de report", () => ouvrir("Reporter — Durée des carbapénèmes")],
  ["report refusé", async () => {
    const rendu = await ouvrir("Reporter — Durée des carbapénèmes");
    await rendu.utilisateur.clear(within(modale()).getByLabelText("Reporter jusqu'au"));
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Reporter l'alerte" }));
    await within(modale()).findByText(/Choisissez une date de report/);
    return rendu;
  }],
  ["modale d'impertinence", () => ouvrir("Déclarer impertinente — Durée des carbapénèmes")],
  ["conflit de version", async () => {
    const rendu = await ouvrir("Marquer vue — Durée des carbapénèmes");
    rendu.decision.modifierParAutrui("a-1");
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Marquer vue" }));
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    return rendu;
  }],
];

describe("écran des alertes (VM-10, EF-11)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("écrit la priorité, le motif, la nouveauté et annonce les nouvelles du jour sans voler le focus", async () => {
    // Act
    rendre();

    // Assert
    const tableau = await screen.findByRole("table");
    expect(within(tableau).getByText("1 — Urgente")).toBeInTheDocument();
    expect(within(tableau).getByText("MERO administré depuis 9 jours (seuil : 7 jours).")).toBeInTheDocument();
    expect(within(tableau).getByText("Nouvelle")).toBeInTheDocument();
    expect(within(tableau).getByText(/Avertissement de prescription/)).toBeInTheDocument();
    expect(within(tableau).getByText(/hors du paramètre doseMax/)).toBeInTheDocument();
    expect(within(tableau).getByText(/Reportée jusqu'au 5 décembre 2026/)).toBeInTheDocument();
    expect(screen.getByText("1 nouvelle alerte aujourd'hui sur cette page.")).toHaveAttribute("role", "status");
    expect(screen.getByRole("link", { name: "Ouvrir le dossier de l'usager — Durée des carbapénèmes" })).toHaveAttribute("href", "/patients/p-1");
  });

  it("marque une alerte vue puis relit la liste", async () => {
    // Arrange
    const { utilisateur, decision } = await ouvrir("Marquer vue — Durée des carbapénèmes");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Marquer vue" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(decision.alertes.find((alerte) => alerte.id === "a-1")?.etat).toBe("VUE");
  });

  it("reporte une alerte à la date choisie", async () => {
    // Arrange
    const { utilisateur, decision } = await ouvrir("Reporter — Durée des carbapénèmes");
    const date = within(modale()).getByLabelText("Reporter jusqu'au");
    await utilisateur.clear(date);
    await utilisateur.type(date, "2026-12-10");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Reporter l'alerte" }));

    // Assert
    await waitFor(() => { expect(decision.alertes.find((alerte) => alerte.id === "a-1")?.reporteeAu).toBe("2026-12-10"); });
  });

  it("déclare une alerte impertinente avec son motif", async () => {
    // Arrange
    const { utilisateur, decision } = await ouvrir("Déclarer impertinente — Durée des carbapénèmes");
    await utilisateur.type(within(modale()).getByLabelText("Motif"), "Prophylaxie documentée");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Déclarer impertinente" }));

    // Assert
    await waitFor(() => { expect(decision.alertes.find((alerte) => alerte.id === "a-1")?.etat).toBe("IMPERTINENTE"); });
  });

  it("refuse un motif vide en le disant sous le champ", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Déclarer impertinente — Durée des carbapénèmes");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Déclarer impertinente" }));

    // Assert
    expect(await within(modale()).findByText("Indiquez un motif de 1 à 500 caractères.")).toBeInTheDocument();
  });

  it("nomme l'auteur d'une version dépassée puis recharge la version courante", async () => {
    // Arrange
    const { utilisateur, decision } = await ouvrir("Marquer vue — Durée des carbapénèmes");
    decision.modifierParAutrui("a-1");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Marquer vue" }));

    // Act
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));

    // Assert
    expect(await within(modale()).findByText(/Version courante rechargée/)).toBeInTheDocument();
    await utilisateur.click(within(modale()).getByRole("button", { name: "Marquer vue" }));
    await waitFor(() => { expect(decision.alertes.find((alerte) => alerte.id === "a-1")?.etat).toBe("VUE"); });
  });

  it("filtre par état, priorité et nouvelles du jour", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("État"), "REPORTEE");
    await utilisateur.selectOptions(screen.getByLabelText("Priorité"), "FAIBLE");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByText("Durée des carbapénèmes")).not.toBeInTheDocument(); });
    expect(screen.getByText(/^Dose de méropénem/)).toBeInTheDocument();
  });

  it("n'annonce aucune nouvelle quand seules les nouvelles du jour sont demandées et qu'il n'y en a pas", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new DecisionMemoire([DOSE]));
    await screen.findByRole("table");
    await utilisateur.click(screen.getByLabelText("Nouvelles du jour seulement"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    expect(await screen.findByText("Aucune alerte ne correspond aux filtres.")).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture de l'échelle de priorité comme de la liste", async () => {
    // Act
    rendre(enPanne());

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("alert")).toHaveLength(2); });
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("propose d'intervenir sur une alerte ouverte avec la permission de consigner (VM-12)", async () => {
    // Arrange
    const configuration = pharmacien();
    configuration.permissions = [...configuration.permissions, "intervention.creer"];

    // Act
    rendreRoute(CHEMIN, { decision: new DecisionMemoire([DUREE, { ...DOSE, etat: "TRAITEE" }]), configuration });

    // Assert
    expect(await screen.findByRole("link", { name: "Intervenir — Durée des carbapénèmes" }))
      .toHaveAttribute("href", "/antibiogouvernance/interventions?patientId=p-1&alerteId=a-1");
    expect(screen.queryByRole("link", { name: "Intervenir — Dose de méropénem" })).not.toBeInTheDocument();
  });

  it("ne propose aucune action sans la permission de traiter", async () => {
    // Act
    rendre(new DecisionMemoire([DUREE]), "fr-CA", false);

    // Assert
    await screen.findByRole("table");
    expect(screen.queryByRole("button", { name: /Marquer vue/ })).not.toBeInTheDocument();
  });

  it("s'affiche en anglais canadien", async () => {
    // Act
    rendre(new DecisionMemoire([DUREE]), "en-CA");

    // Assert
    expect(await screen.findByText("MERO given for 9 days (threshold: 7 days).")).toBeInTheDocument();
    expect(within(screen.getByRole("table")).getByText("1 — Urgent")).toBeInTheDocument();
  });
});
