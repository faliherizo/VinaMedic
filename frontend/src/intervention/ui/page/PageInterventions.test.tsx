import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { InterventionMemoire } from "../../../test/InterventionMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { AlerteATraiter, EntreeHistorique, InterventionDetaillee } from "../../domaine/modele/Intervention";

const CHEMIN = "/antibiogouvernance/interventions";
const CONSIGNATION: EntreeHistorique = { rang: 1, nature: "CONSIGNATION", datee: "2026-11-27", le: "2026-11-27T10:00:00Z",
  par: "Pharm. Léa Roy", type: { code: "DESESCALADE", libelles: { "fr-CA": "Désescalade" } }, resultat: null,
  texte: "Passer à la ceftriaxone", motif: null };
const DESESCALADE: InterventionDetaillee = {
  id: "i-1", patientId: "p-1", alerteId: "a-1", du: "2026-11-27", type: { code: "DESESCALADE", libelles: { "fr-CA": "Désescalade", "en-CA": "De-escalation" } },
  resultat: null, recommandation: "Passer à la ceftriaxone", consigneeLe: "2026-11-27T10:00:00Z", consigneePar: "Pharm. Léa Roy",
  dernierSuiviDu: null, entrees: 1, version: 0, historique: [CONSIGNATION],
  lieu: { installationCode: "HBC", uniteNom: "Soins intensifs" },
};
const ARRET: InterventionDetaillee = {
  ...DESESCALADE, id: "i-2", patientId: "p-2", alerteId: null, du: "2026-11-20", type: { code: "ARRET", libelles: { "fr-CA": "Arrêt du traitement" } },
  resultat: { code: "ACCEPTEE", libelles: { "fr-CA": "Acceptée" } }, dernierSuiviDu: "2026-11-21", entrees: 3, consigneePar: null,
  lieu: null,
  historique: [
    CONSIGNATION,
    { rang: 2, nature: "SUIVI", datee: "2026-11-21", le: "2026-11-21T09:00:00Z", par: "Pharm. Léa Roy", type: null,
      resultat: { code: "ACCEPTEE", libelles: { "fr-CA": "Acceptée" } }, texte: "Prescripteur joint", motif: null },
    { rang: 3, nature: "CORRECTION", datee: "2026-11-21", le: "2026-11-21T10:00:00Z", par: null,
      type: { code: "ARRET", libelles: { "fr-CA": "Arrêt du traitement" } }, resultat: null, texte: null, motif: "Type mal choisi" }],
};
const ALERTE: AlerteATraiter = { id: "a-9", patientId: "p-1", regle: { code: "DUREE", libelles: { "fr-CA": "Durée des carbapénèmes" } },
  motif: { code: "decision.motif.duree-depassee", arguments: { molecule: "MERO", jours: "9", seuil: "7" } }, version: 2 };

function pharmacien(permissions: readonly string[] = ["intervention.lire", "intervention.creer", "intervention.modifier"]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}

function memoire(): InterventionMemoire {
  return new InterventionMemoire([DESESCALADE, ARRET], [ALERTE]);
}

function rendre(options: { readonly intervention?: InterventionMemoire; readonly chemin?: string; readonly langue?: string;
  readonly permissions?: readonly string[] } = {}) {
  const intervention = options.intervention ?? memoire();
  return { intervention, ...rendreRoute(options.chemin ?? CHEMIN, { intervention, langue: options.langue ?? "fr-CA",
    configuration: pharmacien(options.permissions) }) };
}

async function ouvrir(nom: string, intervention = memoire()) {
  const utilisateur = userEvent.setup();
  const rendu = rendre({ intervention });
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function enPanne(): InterventionMemoire {
  const intervention = memoire();
  intervention.estEnPanne = true;
  return intervention;
}

const DEPUIS_ALERTE = `${CHEMIN}?patientId=p-1&alerteId=a-9`;

/** Interventions dont les filtres proposent deux unités ; seul l'usager de DESESCALADE séjourne en médecine. */
function avecUnites(): InterventionMemoire {
  const intervention = memoire();
  intervention.unites = [{ id: "u-med", nom: "Médecine 4e est", installationNom: "Hôpital de Sept-Îles" },
    { id: "u-chir", nom: "Chirurgie", installationNom: "Hôpital de Baie-Comeau" }];
  intervention.usagersParUnite = { "u-med": ["p-1"], "u-chir": ["p-2"] };
  return intervention;
}

function filtres(): HTMLElement {
  return screen.getByRole("form", { name: "Filtrer les interventions" });
}

/** Chaque état de l'écran, atteint par l'utilisateur, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["liste", async () => { const rendu = rendre(); await screen.findByRole("table"); return rendu; }],
  ["liste vide", async () => { const rendu = rendre({ intervention: new InterventionMemoire() }); await screen.findByText(/Aucune intervention/); return rendu; }],
  ["lecture en échec", async () => { const rendu = rendre({ intervention: enPanne() }); await screen.findAllByRole("alert"); return rendu; }],
  ["consignation depuis une alerte", async () => { const rendu = rendre({ chemin: DEPUIS_ALERTE }); await screen.findByText("Durée des carbapénèmes"); return rendu; }],
  ["consignation refusée", async () => {
    const utilisateur = userEvent.setup();
    const rendu = rendre({ chemin: DEPUIS_ALERTE });
    await screen.findByText("Durée des carbapénèmes");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Consigner l'intervention" }));
    await within(modale()).findByText("Choisissez un type d'intervention en vigueur.");
    return rendu;
  }],
  ["filtres combinés portés par l'adresse", async () => {
    const rendu = rendre({ intervention: avecUnites(), chemin: `${CHEMIN}?type=DESESCALADE&unite=u-med&du=2026-11-01&au=2026-11-30` });
    await screen.findByRole("checkbox", { name: "Médecine 4e est — Hôpital de Sept-Îles" });
    await screen.findByRole("table");
    return rendu;
  }],
  ["période inversée refusée", async () => {
    const rendu = rendre();
    await screen.findByRole("table");
    const utilisateur = userEvent.setup();
    await utilisateur.type(within(filtres()).getByLabelText("Du"), "2026-11-30");
    await utilisateur.type(within(filtres()).getByLabelText("Au"), "2026-11-01");
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Appliquer les filtres" }));
    await within(filtres()).findByText(/La date de fin précède la date de début/);
    return rendu;
  }],
  ["modale de suivi", () => ouvrir("Ajouter un suivi — Désescalade du 27 novembre 2026")],
  ["modale de correction", () => ouvrir("Corriger — Désescalade du 27 novembre 2026")],
  ["historique", async () => {
    const rendu = await ouvrir("Historique — Arrêt du traitement du 20 novembre 2026");
    await within(modale()).findByRole("list");
    return rendu;
  }],
  ["conflit de version", async () => {
    const rendu = await ouvrir("Ajouter un suivi — Désescalade du 27 novembre 2026");
    rendu.intervention.modifierParAutrui("i-1");
    await rendu.utilisateur.type(within(modale()).getByLabelText("Commentaire"), "Appel");
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter le suivi" }));
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    return rendu;
  }],
];

describe("écran des interventions (VM-12, EF-13)", () => {
  // Le suivi part d'aujourd'hui (ModaleSuivi) et la doublure date son « maintenant » au 28 novembre 2026 : la date est figée
  // pour que l'essai ne dépende pas du jour où il est joué.
  beforeEach(() => { vi.useFakeTimers({ toFake: ["Date"] }); vi.setSystemTime(new Date(2026, 10, 28, 9, 0)); });
  afterEach(() => { vi.useRealTimers(); });

  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("écrit le type, la recommandation, le résultat en texte et le suivi, et annonce le nombre", async () => {
    // Act
    rendre();

    // Assert
    const tableau = await screen.findByRole("table");
    expect(within(tableau).getByText("En attente de réponse")).toBeInTheDocument();
    expect(within(tableau).getByText("Acceptée")).toBeInTheDocument();
    expect(within(tableau).getByText("21 novembre 2026")).toBeInTheDocument();
    expect(within(tableau).getByText("Aucun suivi")).toBeInTheDocument();
    expect(screen.getByText("2 interventions correspondent aux filtres.")).toHaveAttribute("role", "status");
  });

  it("désigne l'usager par son identifiant court, lien vers sa fiche, et écrit son lieu (VM-27, EF-17)", async () => {
    // Act
    rendre();

    // Assert
    const [, desescalade, arret] = within(await screen.findByRole("table")).getAllByRole("row");
    expect(desescalade).toHaveTextContent(/Fiche de l'usager p-1\s*Soins intensifs \(HBC\)/);
    expect(arret).toHaveTextContent(/Fiche de l'usager p-2\s*Lieu non disponible/);
    expect(screen.getByRole("link", { name: "Fiche de l'usager p-1" })).toHaveAttribute("href", "/patients/p-1");
    expect(screen.getByRole("link", { name: "Fiche de l'usager p-2" })).toHaveAttribute("href", "/patients/p-2");
  });

  it("combine types, unités, période et attente de réponse, puis porte les filtres dans l'adresse (VM-26)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre({ intervention: avecUnites() });
    await screen.findByRole("table");
    await utilisateur.click(within(filtres()).getByRole("checkbox", { name: "Désescalade" }));
    await utilisateur.click(within(filtres()).getByRole("checkbox", { name: "Arrêt du traitement" }));
    await utilisateur.click(await within(filtres()).findByRole("checkbox", { name: "Médecine 4e est — Hôpital de Sept-Îles" }));
    await utilisateur.type(within(filtres()).getByLabelText("Du"), "2026-11-25");
    await utilisateur.click(within(filtres()).getByLabelText("En attente de réponse seulement"));

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    expect(await screen.findByText("1 intervention correspond aux filtres.")).toBeInTheDocument();
    expect(within(screen.getByRole("table")).queryByText("Arrêt du traitement")).not.toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?type=DESESCALADE&type=ARRET&unite=u-med&du=2026-11-25&enAttente=true");
  });

  it("rend la même liste depuis un lien partagé, cases et dates reprises", async () => {
    // Act
    rendre({ intervention: avecUnites(), chemin: `${CHEMIN}?resultat=ACCEPTEE&unite=u-chir&au=2026-11-20` });

    // Assert
    expect(await screen.findByText("1 intervention correspond aux filtres.")).toBeInTheDocument();
    expect(within(filtres()).getByRole("checkbox", { name: "Acceptée" })).toBeChecked();
    expect(await within(filtres()).findByRole("checkbox", { name: "Chirurgie — Hôpital de Baie-Comeau" })).toBeChecked();
    expect(within(filtres()).getByLabelText("Au")).toHaveValue("2026-11-20");
  });

  it("garde visible et cochée une unité de l'adresse hors des unités proposées", async () => {
    // Act
    rendre({ intervention: avecUnites(), chemin: `${CHEMIN}?unite=u-fermee` });

    // Assert
    expect(await within(filtres()).findByRole("checkbox", { name: "u-fermee" })).toBeChecked();
  });

  it("refuse une période inversée sous la date de fin, sans changer la liste ni l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre();
    await screen.findByRole("table");
    await utilisateur.type(within(filtres()).getByLabelText("Du"), "2026-11-30");
    await utilisateur.type(within(filtres()).getByLabelText("Au"), "2026-11-01");

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    expect(within(filtres()).getByLabelText("Au")).toHaveAttribute("aria-invalid", "true");
    expect(within(filtres()).getByText(/La date de fin précède la date de début/)).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("");
  });

  it("nomme sous la date le refus de l'API pour une date que le poste n'a pas pu contrôler", async () => {
    // Act
    rendre({ chemin: `${CHEMIN}?du=2026-11-30&au=2026-11-01` });

    // Assert
    expect(await within(filtres()).findByText(/La date de fin précède la date de début/)).toBeInTheDocument();
  });

  it("efface les filtres en gardant l'usager désigné", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre({ chemin: `${CHEMIN}?patientId=p-2&type=DESESCALADE&page=1` });
    await screen.findByText("Aucune intervention ne correspond aux filtres.");

    // Act
    await utilisateur.click(within(filtres()).getByRole("button", { name: "Effacer les filtres" }));

    // Assert
    expect(await screen.findByText("1 intervention correspond aux filtres.")).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?patientId=p-2");
  });

  it("annonce une liste vide après un filtre de résultat sans correspondance", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await screen.findByRole("table");
    await utilisateur.click(within(filtres()).getByRole("checkbox", { name: "Refusée" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Appliquer les filtres" }));

    // Assert
    expect(await screen.findByText("Aucune intervention ne correspond aux filtres.")).toBeInTheDocument();
  });

  it("consigne une intervention depuis une alerte avec la version lue de l'alerte", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { intervention } = rendre({ chemin: DEPUIS_ALERTE });
    expect(await screen.findByText("MERO administré depuis 9 jours (seuil : 7 jours).")).toBeInTheDocument();
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type d'intervention"), "ARRET");
    await utilisateur.type(within(modale()).getByLabelText("Recommandation"), "Cesser le méropénem");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Résultat"), "ACCEPTEE");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Consigner l'intervention" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(intervention.interventions[0]).toMatchObject({ patientId: "p-1", alerteId: "a-9", type: { code: "ARRET" },
      resultat: { code: "ACCEPTEE" }, recommandation: "Cesser le méropénem" });
  });

  it("nomme l'auteur d'une alerte modifiée entre-temps puis consigne sur la version relue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { intervention } = rendre({ chemin: DEPUIS_ALERTE });
    await screen.findByText("Durée des carbapénèmes");
    intervention.modifierParAutrui("a-9");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type d'intervention"), "ARRET");
    await utilisateur.type(within(modale()).getByLabelText("Recommandation"), "Cesser");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Consigner l'intervention" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    await waitFor(() => { expect(within(modale()).queryByRole("button", { name: "Recharger la version courante" })).not.toBeInTheDocument(); });

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Consigner l'intervention" }));

    // Assert
    await waitFor(() => { expect(intervention.interventions[0]?.alerteId).toBe("a-9"); });
  });

  it("annonce une alerte introuvable à la consignation", async () => {
    // Act
    rendre({ chemin: `${CHEMIN}?patientId=p-1&alerteId=a-404` });

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByText("Cette alerte est introuvable.")).toBeInTheDocument();
  });

  it("n'ouvre pas la consignation sans la permission de consigner", async () => {
    // Act
    rendre({ chemin: DEPUIS_ALERTE, permissions: ["intervention.lire"] });

    // Assert
    await screen.findByRole("table");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Ajouter un suivi/ })).not.toBeInTheDocument();
  });

  it("consigne une intervention hors alerte pour l'usager filtré, puis affiche tous les usagers", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { intervention } = rendre({ chemin: `${CHEMIN}?patientId=p-2` });
    expect(await screen.findByText("1 intervention correspond aux filtres.")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Nouvelle intervention pour cet usager" }));
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type d'intervention"), "DESESCALADE");
    await utilisateur.type(within(modale()).getByLabelText("Recommandation"), "Réévaluer");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Consigner l'intervention" }));
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher les interventions de tous les usagers" }));

    // Assert
    expect(intervention.interventions[0]).toMatchObject({ patientId: "p-2", alerteId: null, resultat: null });
    expect(await screen.findByText("3 interventions correspondent aux filtres.")).toBeInTheDocument();
  });

  it("ajoute un suivi daté avec le résultat obtenu", async () => {
    // Arrange
    const { utilisateur, intervention } = await ouvrir("Ajouter un suivi — Désescalade du 27 novembre 2026");
    const date = within(modale()).getByLabelText("Date du suivi");
    await utilisateur.clear(date);
    await utilisateur.type(date, "2026-11-28");
    await utilisateur.type(within(modale()).getByLabelText("Commentaire"), "Prescripteur joint");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Résultat obtenu"), "REFUSEE");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter le suivi" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(intervention.interventions.find((courante) => courante.id === "i-1")).toMatchObject({ dernierSuiviDu: "2026-11-28",
      resultat: { code: "REFUSEE" }, entrees: 2 });
  });

  it("refuse un suivi sans commentaire en le disant sous le champ", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Ajouter un suivi — Désescalade du 27 novembre 2026");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter le suivi" }));

    // Assert
    expect(await within(modale()).findByText("Saisissez un commentaire de 1 à 2 000 caractères.")).toBeInTheDocument();
  });

  it("nomme l'auteur d'une version dépassée puis ajoute le suivi sur la version relue, saisie conservée", async () => {
    // Arrange
    const { utilisateur, intervention } = await ouvrir("Ajouter un suivi — Désescalade du 27 novembre 2026");
    intervention.modifierParAutrui("i-1");
    await utilisateur.type(within(modale()).getByLabelText("Commentaire"), "Appel");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter le suivi" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    expect(await within(modale()).findByText(/Version courante rechargée/)).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter le suivi" }));

    // Assert
    await waitFor(() => { expect(intervention.interventions.find((courante) => courante.id === "i-1")?.entrees).toBe(2); });
  });

  it("annonce l'échec de la relecture d'une intervention disparue après un conflit", async () => {
    // Arrange
    const { utilisateur, intervention } = await ouvrir("Corriger — Désescalade du 27 novembre 2026");
    intervention.modifierParAutrui("i-1");
    await utilisateur.type(within(modale()).getByLabelText("Motif de la correction"), "Erreur");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type corrigé"), "ARRET");
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la correction" }));
    const recharger = await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    intervention.interventions = [];

    // Act
    await utilisateur.click(recharger);

    // Assert
    expect(await within(modale()).findByText("Cette intervention est introuvable.")).toBeInTheDocument();
  });

  it("corrige le résultat avec un motif ; l'historique garde l'entrée corrigée", async () => {
    // Arrange
    const { utilisateur, intervention } = await ouvrir("Corriger — Désescalade du 27 novembre 2026");
    await utilisateur.type(within(modale()).getByLabelText("Motif de la correction"), "Réponse mal notée");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Résultat corrigé"), "ACCEPTEE");
    await utilisateur.type(within(modale()).getByLabelText("Recommandation corrigée"), "Passer à la céfazoline");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la correction" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    const corrigee = intervention.interventions.find((courante) => courante.id === "i-1");
    expect(corrigee).toMatchObject({ resultat: { code: "ACCEPTEE" }, recommandation: "Passer à la céfazoline", entrees: 2 });
    expect(corrigee?.historique.map((entree) => entree.nature)).toEqual(["CONSIGNATION", "CORRECTION"]);
  });

  it("refuse une correction qui ne change rien", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Corriger — Désescalade du 27 novembre 2026");
    await utilisateur.type(within(modale()).getByLabelText("Motif de la correction"), "Rien");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la correction" }));

    // Assert
    expect(await within(modale()).findByText("Corrigez au moins une valeur : type, résultat ou recommandation.")).toBeInTheDocument();
  });

  it("montre l'historique daté, nommé et typé, correction et motif compris", async () => {
    // Act
    await ouvrir("Historique — Arrêt du traitement du 20 novembre 2026");

    // Assert
    const entrees = within(await within(modale()).findByRole("list")).getAllByRole("listitem");
    expect(entrees.map((entree) => within(entree).getByRole("heading").textContent)).toEqual([
      "Consignation — 27 novembre 2026 — Pharm. Léa Roy", "Suivi — 21 novembre 2026 — Pharm. Léa Roy",
      "Correction — 21 novembre 2026 — une autre personne"]);
    expect(within(entrees[2] ?? modale()).getByText("Motif : Type mal choisi")).toBeInTheDocument();
    expect(within(entrees[1] ?? modale()).getByText("Résultat : Acceptée")).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture d'un historique", async () => {
    // Arrange
    const intervention = memoire();
    const utilisateur = userEvent.setup();
    rendre({ intervention });
    const bouton = await screen.findByRole("button", { name: "Historique — Désescalade du 27 novembre 2026" });
    intervention.interventions = intervention.interventions.filter((courante) => courante.id !== "i-1");

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(await within(modale()).findByText("Cette intervention est introuvable.")).toBeInTheDocument();
  });

  it("annonce l'échec de la lecture des catalogues comme de la liste", async () => {
    // Act
    rendre({ intervention: enPanne() });

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("alert")).toHaveLength(2); });
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("s'affiche en anglais canadien", async () => {
    // Act
    rendre({ langue: "en-CA" });

    // Assert
    expect(await screen.findByText("Awaiting response")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "History — De-escalation of November 27, 2026" })).toBeInTheDocument();
  });
});
