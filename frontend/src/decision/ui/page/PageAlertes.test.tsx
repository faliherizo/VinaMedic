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
  lieu: { installationCode: "HBC", uniteNom: "Soins intensifs" },
};
const DOSE: Alerte = {
  ...DUREE, id: "a-2", patientId: "p-2", regle: { id: "r-2", code: "DOSE", libelles: { "fr-CA": "Dose de méropénem" } },
  strategie: "PRESCRIPTION_HORS_PARAMETRES", nature: "AVERTISSEMENT", priorite: { code: "FAIBLE", rang: 2 }, etat: "REPORTEE",
  estNouvelleDuJour: false, reporteeAu: "2026-12-05", lieu: null,
  motif: { code: "decision.motif.prescription-hors-parametres", arguments: { parametre: "doseMax", molecule: "MERO", dose: "4", seuil: "2", unite: "G" } },
};

function pharmacien(traiter = true): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "decision.alertes.lire", ...(traiter ? ["decision.alertes.traiter"] : [])];
  return configuration;
}

function rendre(decision = new DecisionMemoire([DUREE, DOSE]), langue = "fr-CA", traiter = true, adresse = "") {
  return { decision, ...rendreRoute(CHEMIN + adresse, { decision, langue, configuration: pharmacien(traiter) }) };
}

/** Dépistage dont les filtres proposent deux règles et deux unités ; seul l'usager de DOSE séjourne en médecine. */
function avecOptions(alertes: readonly Alerte[] = [DUREE, DOSE]): DecisionMemoire {
  const decision = new DecisionMemoire(alertes);
  decision.options = { unites: [{ id: "u-med", nom: "Médecine 4e est", installationNom: "Hôpital de Sept-Îles" },
    { id: "u-chir", nom: "Chirurgie", installationNom: "Hôpital de Baie-Comeau" }],
  regles: [{ code: "DOSE", libelles: { "fr-CA": "Dose de méropénem" } }, { code: "DUREE", libelles: { "fr-CA": "Durée des carbapénèmes" } }] };
  decision.usagersParUnite = { "u-med": ["p-2"], "u-chir": ["p-1"] };
  return decision;
}

function filtres(): HTMLElement {
  return screen.getByRole("form", { name: "Filtrer les alertes" });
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
  ["filtres combinés portés par l'adresse", async () => {
    const rendu = rendre(avecOptions(), "fr-CA", true, "?etat=REPORTEE&regle=DOSE&unite=u-med");
    await screen.findByRole("checkbox", { name: "Médecine 4e est — Hôpital de Sept-Îles" });
    await screen.findByRole("table");
    return rendu;
  }],
  ["liste ouverte sur un usager depuis sa fiche (VM-27)", async () => {
    const rendu = rendre(new DecisionMemoire([DUREE, DOSE]), "fr-CA", true, "?patientId=p-1");
    await screen.findByText("Seules les alertes de l'usager p-1 sont affichées.");
    await screen.findByRole("table");
    return rendu;
  }],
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

  it("combine états, priorités, règles et unités, puis porte les filtres dans l'adresse (VM-26)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre(avecOptions());
    await screen.findByRole("table");
    const formulaire = filtres();
    await utilisateur.click(within(formulaire).getByRole("checkbox", { name: "Reportée" }));
    await utilisateur.click(within(formulaire).getByRole("checkbox", { name: "Nouvelle" }));
    await utilisateur.click(within(formulaire).getByRole("checkbox", { name: "2 — Faible" }));
    await utilisateur.click(within(formulaire).getByRole("checkbox", { name: "Dose de méropénem" }));
    await utilisateur.click(await within(formulaire).findByRole("checkbox", { name: "Médecine 4e est — Hôpital de Sept-Îles" }));

    // Act
    await utilisateur.click(within(formulaire).getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    await waitFor(() => { expect(screen.queryByText("Durée des carbapénèmes", { selector: "td *, td" })).not.toBeInTheDocument(); });
    expect(within(screen.getByRole("table")).getByText(/^Dose de méropénem/)).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?etat=NOUVELLE&etat=REPORTEE&priorite=FAIBLE&regle=DOSE&unite=u-med");
  });

  it("garde visible et cochée une valeur de l'adresse qu'aucune option ne propose, pour qu'on puisse la retirer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre(avecOptions(), "fr-CA", true, "?regle=RETIREE&regle=DOSE");
    const retiree = await within(filtres()).findByRole("checkbox", { name: "RETIREE" });
    await utilisateur.click(retiree);

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    await waitFor(() => { expect(routeur.state.location.search).toBe("?regle=DOSE"); });
  });

  it("rend la même liste depuis un lien partagé, page comprise, cases cochées", async () => {
    // Arrange
    const nouvelles = Array.from({ length: 12 }, (_, rang): Alerte => ({ ...DUREE, id: `n-${String(rang)}`, patientId: `p-n${String(rang)}` }));

    // Act
    rendre(new DecisionMemoire([...nouvelles, DOSE]), "fr-CA", true, "?etat=NOUVELLE&page=2");

    // Assert
    expect(await screen.findByText("Page 2 sur 2")).toBeInTheDocument();
    expect(within(screen.getByRole("table")).getAllByRole("row")).toHaveLength(3);
    expect(within(filtres()).getByRole("checkbox", { name: "Nouvelle" })).toBeChecked();
    expect(within(filtres()).getByRole("checkbox", { name: "Reportée" })).not.toBeChecked();
  });

  it("porte la page dans l'adresse en gardant les filtres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nouvelles = Array.from({ length: 12 }, (_, rang): Alerte => ({ ...DUREE, id: `n-${String(rang)}`, patientId: `p-n${String(rang)}` }));
    const { routeur } = rendre(new DecisionMemoire([...nouvelles, DOSE]), "fr-CA", true, "?etat=NOUVELLE");
    await screen.findByText("Page 1 sur 2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByText("Page 2 sur 2")).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?etat=NOUVELLE&page=2");
  });

  it("efface tous les filtres d'un geste et revient à la première page", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre(avecOptions(), "fr-CA", true, "?etat=REPORTEE&unite=u-chir&page=1");
    await screen.findByText("Aucune alerte ne correspond aux filtres.");

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Effacer les filtres" }));

    // Assert
    expect(await screen.findByRole("table")).toBeInTheDocument();
    expect(within(screen.getByRole("table")).getAllByRole("row")).toHaveLength(3);
    expect(routeur.state.location.search).toBe("");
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

  it("désigne l'usager par son identifiant court et écrit son lieu, ou qu'il n'est pas disponible (VM-27, EF-17)", async () => {
    // Act
    rendre();

    // Assert
    const [, duree, dose] = within(await screen.findByRole("table")).getAllByRole("row");
    expect(duree).toHaveTextContent(/1 — Urgentep-1\s*Soins intensifs \(HBC\)Durée des carbapénèmes/);
    expect(dose).toHaveTextContent(/2 — Faiblep-2\s*Lieu non disponibleDose de méropénem/);
  });

  it("dit que la liste est limitée à un usager et la rend à tous d'un geste (VM-27)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new DecisionMemoire([DUREE, DOSE]), "fr-CA", true, "?patientId=p-1");
    await screen.findByRole("cell", { name: /^p-1\s*Soins intensifs \(HBC\)$/ });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher les alertes de tous les usagers" }));

    // Assert
    expect(await screen.findByRole("cell", { name: /^p-2\s*Lieu non disponible$/ })).toBeInTheDocument();
    expect(screen.queryByText("Seules les alertes de l'usager p-1 sont affichées.")).not.toBeInTheDocument();
  });

  it("s'affiche en anglais canadien", async () => {
    // Act
    rendre(new DecisionMemoire([DUREE]), "en-CA");

    // Assert
    expect(await screen.findByText("MERO given for 9 days (threshold: 7 days).")).toBeInTheDocument();
    expect(within(screen.getByRole("table")).getByText("1 — Urgent")).toBeInTheDocument();
  });
});
