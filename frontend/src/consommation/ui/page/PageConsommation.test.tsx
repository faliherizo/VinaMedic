import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { ConsommationMemoire, type ResultatMemoire } from "../../../test/ConsommationMemoire";
import { DIMENSIONS, H1, indicateurs, PAR_MEDECIN, PAR_MOLECULE_ET_VOIE, PAR_UNITE, TOTAL } from "../../../test/donneesConsommation";
import { rendreRoute } from "../../../test/rendu";

const PERIODE = "du=2026-07-01&au=2026-07-10";
const PAR_UNITES = `/consommation?${PERIODE}&regrouperPar=UNITE`;

function lecteur(permissions: readonly string[] = [...TOUTES_PERMISSIONS, "consommation.lire"]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = permissions;
  return configuration;
}

function rendre(chemin = PAR_UNITES, consommation = new ConsommationMemoire(PAR_UNITE, DIMENSIONS), langue = "fr-CA") {
  return { consommation, ...rendreRoute(chemin, { consommation, configuration: lecteur(), langue }) };
}

function enAttente(): ConsommationMemoire {
  const consommation = new ConsommationMemoire(PAR_UNITE, DIMENSIONS);
  consommation.calculer = () => new Promise(() => undefined);
  consommation.lireDimensions = () => new Promise(() => undefined);
  return consommation;
}

function refusee(erreur: ErreurApi): ConsommationMemoire {
  const consommation = new ConsommationMemoire(PAR_UNITE, DIMENSIONS);
  consommation.calculer = () => Promise.reject(erreur);
  return consommation;
}

function tableau(): Promise<HTMLElement> {
  return screen.findByRole("table", { name: /^Consommation du 1 juillet 2026 au 10 juillet 2026/ });
}

function ligne(table: HTMLElement, entete: string): HTMLElement {
  const cellule = within(table).getByRole("rowheader", { name: entete });
  return cellule.closest("tr") as HTMLElement;
}

function cellules(rangee: HTMLElement): string[] {
  return within(rangee).getAllByRole("cell").map((cellule) => cellule.textContent.replace(/\s/gu, " "));
}

function filtres(): HTMLElement {
  return screen.getByRole("search", { name: "Filtres de la consommation" });
}

const ONZE_UNITES: ResultatMemoire = { ...PAR_UNITE, lignes: Array.from({ length: 11 }, (_inutile, rang) => ({
  installation: H1, unite: { id: `u-${String(rang)}`, code: `U${String(rang).padStart(2, "0")}`, nom: null }, molecule: null, classeAtc: null,
  voie: null, medecin: null, joursPresence: 2, indicateurs: indicateurs({ dot: 1, dotPour1000: 500 }) })) };

/** Chaque état de l'écran (CA-9), atteint comme l'utilisateur l'atteint, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["chargement", async () => { const rendu = rendre(PAR_UNITES, enAttente()); await screen.findAllByRole("status"); return rendu; }],
  ["vide", async () => { const rendu = rendre(PAR_UNITES, new ConsommationMemoire()); await screen.findByText(/^Aucune consommation/); return rendu; }],
  ["tableau, non calculables affichés", async () => { const rendu = rendre(); await tableau(); return rendu; }],
  ["tableau ventilé par molécule et voie", async () => {
    const rendu = rendre(`/consommation?${PERIODE}&regrouperPar=MOLECULE&regrouperPar=VOIE`, new ConsommationMemoire(PAR_MOLECULE_ET_VOIE));
    await tableau(); return rendu;
  }],
  ["erreur du calcul", async () => {
    const rendu = rendre(PAR_UNITES, refusee(new ErreurApi(422, "consommation.volume.depasse"))); await screen.findByRole("alert"); return rendu;
  }],
  ["filtres déployés", async () => { const rendu = rendre(`${PAR_UNITES}&unite=u-a&molecule=AMOX`); await screen.findByLabelText("H1 — Unité A"); return rendu; }],
  ["erreur de saisie", async () => {
    const rendu = rendre("/consommation?du=2026-07-10&au=2026-07-01&classeAtc=J1"); await screen.findByText(/^La date de fin/); return rendu;
  }],
];

describe("PageConsommation", () => {
  afterEach(() => { vi.useRealTimers(); });

  it.each(ETATS)("ne présente aucune violation axe-core dans l'état « %s » (CA-9)", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const releve = await violations(container);

    // Assert
    expect(releve).toEqual([]);
  });

  it("présente numérateurs, dénominateur et indicateurs pour 1 000 jours-présence au centième, total en pied de tableau (CA-1, CA-2)", async () => {
    // Act
    rendre();

    // Assert
    const table = await tableau();
    expect(within(table).getByRole("columnheader", { name: "Jours-présence (dénominateur)" })).toBeInTheDocument();
    expect(cellules(ligne(table, "Unité A"))).toEqual(["9", "3,69", "410,05", "6", "666,67", "6", "666,67", "7", "0"]);
    expect(cellules(ligne(table, "Unité B"))).toEqual(["13", "5,41", "416,21", "8", "615,38", "7", "538,46", "10", "2"]);
    expect(cellules(ligne(table, "Total de la population"))).toEqual(["22", "9,10", "413,69", "13", "590,91", "12", "545,45", "17", "2"]);
    expect(ligne(table, "Total de la population").closest("tfoot")).not.toBeNull();
  });

  it("présente le tableau dans une région défilante, nommée par sa légende et focalisable", async () => {
    // Act
    rendre();

    // Assert
    const region = await screen.findByRole("region", { name: /^Consommation du 1 juillet 2026 au 10 juillet 2026, ventilée par Unité$/ });
    expect(region).toHaveAttribute("tabindex", "0");
  });

  it("signale les administrations non calculables, leur nombre, les molécules et l'effet sur chaque indicateur (CA-4)", async () => {
    // Act
    rendre();

    // Assert
    const encadre = await screen.findByRole("region", { name: "Attention : administrations non calculables" });
    const motifs = within(encadre).getAllByRole("listitem").map((element) => element.textContent);
    expect(motifs).toEqual([
      "Aucune DDD de référence en vigueur pour la voie au jour de l'administration : 1 administration (FOS — Fosfomycine). "
        + "Exclues du numérateur DDD, comptées dans DOT et LOT.",
      "Unité sans conversion vers celle de la DDD : 1 administration (PTZ — Pipéracilline-tazobactam). Exclues du numérateur DDD, comptées dans DOT et LOT.",
      "Hors de tout séjour connu : 2 administrations (CEFTRI). Exclues des trois indicateurs (DDD, DOT, LOT) : leur population est inconnue.",
    ]);
  });

  it("signale à part la dose hors séjour sous un filtre de lieu, non imputée à un lieu (C1)", async () => {
    // Arrange
    const resultat = { ...PAR_UNITE, nonCalculables: [{ motif: "HORS_SEJOUR_NON_ATTRIBUABLE" as const, administrations: 1,
      molecules: ["CEFTRI"] }] };

    // Act
    rendre(PAR_UNITES, new ConsommationMemoire(resultat, DIMENSIONS));

    // Assert
    const encadre = await screen.findByRole("region", { name: "Attention : administrations non calculables" });
    expect(within(encadre).getByRole("listitem")).toHaveTextContent(
      "Hors séjour, non attribuable à la population filtrée : 1 administration (CEFTRI).");
  });

  it("explique, sous une ventilation par lieu, pourquoi la somme des unités peut différer du total", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByText(/^La somme des lignes par unité peut différer du total/u)).toBeInTheDocument();
  });

  it("n'ajoute pas cette explication sans ventilation par lieu", async () => {
    // Act
    rendre(`/consommation?${PERIODE}&regrouperPar=MOLECULE&regrouperPar=VOIE`, new ConsommationMemoire(PAR_MOLECULE_ET_VOIE, DIMENSIONS));

    // Assert
    await tableau();
    expect(screen.queryByText(/^La somme des lignes par unité peut différer du total/u)).toBeNull();
  });

  it("annonce un indicateur absent (dénominateur nul) par un tiret doublé d'un texte, et une dimension non rendue", async () => {
    // Arrange
    const resultat = { ...PAR_MOLECULE_ET_VOIE, total: { ...TOTAL, dddPour1000: null } };

    // Act
    rendre(`/consommation?${PERIODE}&regrouperPar=MOLECULE&regrouperPar=VOIE`, new ConsommationMemoire(resultat));

    // Assert
    const table = await tableau();
    const vanco = ligne(table, "Vancomycine");
    expect(cellules(vanco)[0]).toBe("Non précisé");
    expect(within(vanco).getAllByText("Non calculable : aucun jour-présence")).toHaveLength(2);
    expect(within(ligne(table, "Total de la population")).getByText("Non calculable : aucun jour-présence")).toBeInTheDocument();
    expect(within(table).getAllByRole("rowheader", { name: "AMX — Amoxicilline" })).toHaveLength(2);
    expect(screen.queryByRole("region", { name: /non calculables/ })).not.toBeInTheDocument();
  });

  it("nomme un lieu retiré de l'organisation et, sans ventilation, ne présente que le total", async () => {
    // Arrange
    const retire = { ...PAR_UNITE, lignes: [{ ...PAR_UNITE.lignes[0], installation: null, unite: { id: "u-z", code: null, nom: null },
      molecule: null, classeAtc: null, voie: null, medecin: null, joursPresence: 9, indicateurs: TOTAL }] };

    // Act
    rendre(`/consommation?${PERIODE}&regrouperPar=INSTALLATION&regrouperPar=UNITE&regrouperPar=CLASSE_ATC`, new ConsommationMemoire(retire));

    // Assert
    const table = await tableau();
    expect(cellules(ligne(table, "Non précisé")).slice(0, 2)).toEqual(["Lieu retiré de l'organisation", "Non précisé"]);
  });

  it("sans ventilation, présente la seule population totale", async () => {
    // Act
    rendre(`/consommation?${PERIODE}`);

    // Assert
    const table = await screen.findByRole("table", { name: /total de la population$/ });
    expect(within(table).getByRole("columnheader", { name: "Population" })).toBeInTheDocument();
    expect(within(table).getAllByRole("row")).toHaveLength(2);
  });

  it("propose le mois précédent complet quand l'URL ne porte pas de période", async () => {
    // Arrange
    vi.useFakeTimers({ toFake: ["Date"] });
    vi.setSystemTime(new Date(2026, 10, 27, 9, 0));

    // Act
    const { consommation } = rendre("/consommation");

    // Assert
    expect(await screen.findByLabelText("Du")).toHaveValue("2026-10-01");
    expect(screen.getByLabelText("Au (inclus)")).toHaveValue("2026-10-31");
    expect(consommation.calculs[0]).toMatchObject({ du: "2026-10-01", au: "2026-10-31", regrouperPar: [], page: 1 });
  });

  it("porte dans l'URL les filtres combinés à valeurs multiples, en paramètres répétés (EF-04)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { consommation, routeur } = rendre(`/consommation?${PERIODE}`);
    await utilisateur.click(await screen.findByText(/^Affiner la population/));
    await utilisateur.click(await screen.findByLabelText("H1 — Unité A"));
    await utilisateur.click(screen.getByLabelText("H1 — Unité B"));
    await utilisateur.click(screen.getByLabelText("AMX — Amoxicilline"));
    await utilisateur.click(screen.getByLabelText("IV"));
    await utilisateur.click(screen.getByLabelText("H1 — Hôpital 1"));
    await utilisateur.type(screen.getByLabelText("Classes ATC (préfixes)"), "j01c, J01X");
    await utilisateur.click(within(screen.getByRole("group", { name: "Ventiler par" })).getByLabelText("Unité"));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la consommation" }));

    // Assert
    expect(routeur.state.location.search).toBe(`?${PERIODE}&installation=h1&unite=u-a&unite=u-b&molecule=AMOX&classeAtc=J01C&classeAtc=J01X`
      + "&voie=IV&regrouperPar=UNITE&page=1");
    expect(consommation.calculs.at(-1)).toMatchObject({ installations: ["h1"], unites: ["u-a", "u-b"], molecules: ["AMOX"],
      classesAtc: ["J01C", "J01X"], voies: ["IV"], regrouperPar: ["UNITE"] });
  });

  it("ventile par médecin prescripteur : nom et identifiant, identifiant seul sans nom, doses sans prescripteur annoncées (VM-18)", async () => {
    // Act
    rendre(`/consommation?${PERIODE}&regrouperPar=MEDECIN`, new ConsommationMemoire(PAR_MEDECIN, DIMENSIONS));

    // Assert
    const table = await screen.findByRole("table", { name: /ventilée par Médecin prescripteur/u });
    expect(ligne(table, "Tremblay, Anne (1234567)")).toBeInTheDocument();
    expect(ligne(table, "7654321")).toBeInTheDocument();
    expect(within(table).getAllByRole("rowheader").map((entete) => entete.textContent).slice(0, 3))
      .toEqual(["Tremblay, Anne (1234567)", "7654321", "Non précisé"]);
    expect(await violations(document.body)).toEqual([]);
  });

  it("porte dans l'URL le filtre des médecins prescripteurs saisi (VM-18, EF-07)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { consommation, routeur } = rendre(`/consommation?${PERIODE}`);
    await utilisateur.click(await screen.findByText(/^Affiner la population/));
    await utilisateur.type(screen.getByLabelText("Médecins prescripteurs (identifiants)"), "1234567, 7654321");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher la consommation" }));

    // Assert
    expect(routeur.state.location.search).toBe(`?${PERIODE}&medecin=1234567&medecin=7654321&page=1`);
    expect(consommation.calculs.at(-1)).toMatchObject({ medecins: ["1234567", "7654321"] });
  });

  it("refuse avant tout appel un identifiant de médecin mal formé, en disant quoi corriger (VM-18)", async () => {
    // Act
    const { consommation } = rendre(`/consommation?${PERIODE}&medecin=-12`);

    // Assert
    expect(await screen.findByLabelText("Médecins prescripteurs (identifiants)")).toHaveAccessibleDescription(/Corrigez l'identifiant\.$/u);
    expect(consommation.calculs).toEqual([]);
    expect(await violations(document.body)).toEqual([]);
  });

  it("déploie les filtres portés par l'URL, cases cochées, et le compte des filtres actifs", async () => {
    // Act
    rendre(`${PAR_UNITES}&unite=u-b&classeAtc=J01D`);

    // Assert
    expect(await screen.findByLabelText("H1 — Unité B")).toBeChecked();
    expect(screen.getByLabelText("H1 — Unité A")).not.toBeChecked();
    expect(screen.getByLabelText("Classes ATC (préfixes)")).toHaveValue("J01D");
    expect(screen.getByText(/\(2 filtres actifs\)$/).closest("details")).toHaveAttribute("open");
    expect(screen.getByLabelText("H1 — C")).toBeInTheDocument();
    expect(screen.getByLabelText("H1 — Lieu retiré de l'organisation")).toBeInTheDocument();
  });

  it("refuse avant tout appel une période inversée et un préfixe ATC mal formé, en disant quoi corriger (CA-7)", async () => {
    // Act
    const { consommation } = rendre("/consommation?du=2026-07-10&au=2026-07-01&classeAtc=J1");

    // Assert
    const au = await screen.findByLabelText("Au (inclus)");
    expect(au).toHaveAttribute("aria-invalid", "true");
    expect(au).toHaveAccessibleDescription("La date de fin doit être égale ou postérieure à la date de début.");
    expect(screen.getByLabelText("Classes ATC (préfixes)")).toHaveAccessibleDescription(/corrigez le préfixe\.$/);
    expect(screen.getByLabelText("Du")).toHaveAttribute("aria-invalid", "false");
    expect(consommation.calculs).toEqual([]);
  });

  it("place sur le filtre nommé le refus renvoyé par l'API (400), et l'annonce", async () => {
    // Arrange
    const consommation = refusee(new ErreurApi(400, "commun.validation.invalide", [{ champ: "molecule", code: "consommation.molecule.inconnue" },
      { champ: "voie", code: "commun.validation.requis" }]));

    // Act
    rendre(PAR_UNITES, consommation);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(await screen.findByRole("group", { name: "Molécules" })).toHaveAccessibleDescription("Valeur refusée : corrigez ce filtre.");
    expect(screen.getByRole("group", { name: "Voies" })).toHaveAccessibleDescription("Ce champ est requis.");
    expect(screen.getByText(/^Affiner la population/).closest("details")).toHaveAttribute("open");
  });

  it("annonce un calcul trop volumineux par le motif traduit (422)", async () => {
    // Act
    rendre(PAR_UNITES, refusee(new ErreurApi(422, "consommation.volume.depasse")));

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("réduisez la période ou la population");
  });

  it("annonce l'absence de consommation", async () => {
    // Act
    rendre(PAR_UNITES, new ConsommationMemoire());

    // Assert
    expect(await screen.findByText("Aucune consommation d'antimicrobien pour ces filtres et cette période.")).toBeInTheDocument();
  });

  it("annonce des dimensions illisibles sans empêcher le calcul", async () => {
    // Arrange
    const consommation = new ConsommationMemoire(PAR_UNITE);
    consommation.lireDimensions = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendre(PAR_UNITES, consommation);

    // Assert
    expect(await within(filtres()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
    expect(await tableau()).toBeInTheDocument();
    expect(screen.getByRole("region", { name: /non calculables/ })).toHaveTextContent("(FOSFO)");
  });

  it("annonce un filtre sans valeur proposée", async () => {
    // Act
    rendre(PAR_UNITES, new ConsommationMemoire(PAR_UNITE));

    // Assert
    expect(within(await screen.findByRole("group", { name: "Installations" })).getByText("Aucune valeur proposée.")).toBeInTheDocument();
  });

  it("pagine les lignes côté serveur, la page portée par l'URL", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { consommation, routeur } = rendre(PAR_UNITES, new ConsommationMemoire(ONZE_UNITES, DIMENSIONS));
    const pagination = await screen.findByRole("navigation", { name: "Pagination" });

    // Act
    await utilisateur.click(within(pagination).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByText("Page 2 sur 2")).toBeInTheDocument();
    expect(routeur.state.location.search).toBe(`?${PERIODE}&regrouperPar=UNITE&page=2`);
    expect(consommation.calculs.map((filtresDemandes) => filtresDemandes.page)).toEqual([1, 2]);
  });

  it("s'écrit en anglais, nombres compris (en-CA)", async () => {
    // Act
    rendre(PAR_UNITES, undefined, "en-CA");

    // Assert
    const table = await screen.findByRole("table", { name: /^Antimicrobial use from July 1, 2026 to July 10, 2026, broken down by Unit$/ });
    expect(within(table).getByRole("columnheader", { name: "DDD per 1,000 patient-days" })).toBeInTheDocument();
    expect(cellules(ligne(table, "Unité A")).slice(1, 3)).toEqual(["3.69", "410.05"]);
  });

  it("est proposée au menu avec la permission consommation.lire, sous Antibiogouvernance", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByRole("link", { name: "Consommation des antimicrobiens" })).toHaveAttribute("href", "/consommation");
    expect(screen.getByRole("navigation", { name: "Fil d'Ariane" })).toHaveTextContent("Antibiogouvernance");
    expect(screen.getByRole("heading", { level: 1, name: "Consommation des antimicrobiens" })).toBeInTheDocument();
  });

  it("n'est pas proposée au menu sans la permission consommation.lire", async () => {
    // Act
    rendreRoute("/", { configuration: lecteur(TOUTES_PERMISSIONS) });

    // Assert
    expect(await screen.findByRole("link", { name: "Recherche patient" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Consommation des antimicrobiens" })).not.toBeInTheDocument();
  });
});
