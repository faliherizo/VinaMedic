import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { listesGarnies } from "../../../test/donneesListesTravail";
import { ListesTravailMemoire } from "../../../test/ListesTravailMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { rendreRoute } from "../../../test/rendu";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1948-03-14", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const GERER = "suivi.listes-travail.gerer";
const TRANSFERER = "suivi.suivis.transferer";

function rendre(listesTravail = listesGarnies(), permissions: readonly string[] = [GERER, TRANSFERER]) {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return { listesTravail, utilisateur: userEvent.setup(),
    ...rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), listesTravail, configuration }) };
}

function section(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Suivi de l'usager" });
}

function suivi(): ListesTravailMemoire {
  const memoire = listesGarnies();
  memoire.suivis["p-1"] = { estSuivi: true, responsable: "Julie Roy", estMoi: false, depuis: "2026-11-25T14:00:00Z", version: 2 };
  return memoire;
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrir(bouton: string, memoire = suivi()) {
  const rendu = rendre(memoire);
  await rendu.utilisateur.click(await within(await section()).findByRole("button", { name: bouton }));
  await within(modale()).findByRole("group");
  return rendu;
}

const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["sans responsable", async () => { const rendu = rendre(); await screen.findByText("Personne ne suit cet usager."); return rendu; }],
  ["suivi", async () => { const rendu = rendre(suivi()); await screen.findByText(/Suivi par Julie Roy/); return rendu; }],
  ["modale de transfert", () => ouvrir("Transférer le suivi")],
  ["modale d'ajout à une liste", () => ouvrir("Ajouter à une liste de travail")],
  ["transfert refusé", async () => {
    const rendu = await ouvrir("Transférer le suivi");
    await rendu.utilisateur.click(within(modale()).getByRole("radio", { name: "Julie Roy" }));
    await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Confirmer le transfert" }));
    await within(modale()).findByRole("alert");
    return rendu;
  }],
];

describe("SectionSuiviUsager (VM-09, EF-17)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const trouvees = await violations(container);

    // Assert
    expect(trouvees).toEqual([]);
  });

  it("prend en charge le suivi de l'usager pour soi-même", async () => {
    // Arrange
    const { utilisateur, listesTravail } = rendre();

    // Act
    await utilisateur.click(await within(await section()).findByRole("button", { name: "Prendre en charge le suivi" }));

    // Assert
    expect(await screen.findByText(/Vous suivez cet usager depuis le/)).toBeInTheDocument();
    expect(listesTravail.appels).toContain("prendre p-1 moi");
  });

  it("annonce un refus de prise en charge", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.prendreEnCharge = () => Promise.reject(new ErreurApi(409, "suivi.suivi.deja-pris-en-charge"));
    const { utilisateur } = rendre(memoire);

    // Act
    await utilisateur.click(await within(await section()).findByRole("button", { name: "Prendre en charge le suivi" }));

    // Assert
    expect(await screen.findByText("Quelqu'un suit déjà cet usager : transférez le suivi plutôt.")).toBeInTheDocument();
  });

  it("confie le suivi à une personne choisie tant que personne ne suit l'usager", async () => {
    // Arrange
    const { utilisateur, listesTravail } = rendre();
    await utilisateur.click(await within(await section()).findByRole("button", { name: "Confier le suivi à une personne" }));
    await utilisateur.click(await within(modale()).findByRole("radio", { name: "Marc Tremblay" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Confirmer le transfert" }));

    // Assert
    expect(await screen.findByText(/Suivi par Marc Tremblay/)).toBeInTheDocument();
    expect(listesTravail.appels).toContain("prendre p-1 u-marc");
  });

  it("transfère le suivi sur la version lue", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrir("Transférer le suivi");
    await utilisateur.click(within(modale()).getByRole("radio", { name: "Marc Tremblay" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Confirmer le transfert" }));

    // Assert
    expect(await screen.findByText(/Suivi par Marc Tremblay/)).toBeInTheDocument();
    expect(listesTravail.appels).toContain("transferer p-1 u-marc 2");
  });

  it("dit pourquoi le même responsable ne peut pas recevoir le suivi", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Transférer le suivi");
    await utilisateur.click(within(modale()).getByRole("radio", { name: "Julie Roy" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Confirmer le transfert" }));

    // Assert
    expect(await within(modale()).findByText("Cette personne suit déjà l'usager : choisissez quelqu'un d'autre.")).toBeInTheDocument();
  });

  it("nomme l'auteur d'un transfert concurrent puis transfère sur la version rechargée", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrir("Transférer le suivi");
    listesTravail.suivis["p-1"] = { estSuivi: true, responsable: "Luc Côté", estMoi: false, depuis: "2026-11-27T14:00:00Z", version: 3 };
    await utilisateur.click(within(modale()).getByRole("radio", { name: "Marc Tremblay" }));
    await utilisateur.click(within(modale()).getByRole("button", { name: "Confirmer le transfert" }));
    await utilisateur.click(await within(modale()).findByRole("button", { name: "Recharger la version courante" }));
    await within(modale()).findByText(/Version courante rechargée/);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Confirmer le transfert" }));

    // Assert
    await waitFor(() => { expect(listesTravail.appels).toContain("transferer p-1 u-marc 3"); });
  });

  it("ajoute l'usager à la liste choisie, avec son annotation, et l'annonce", async () => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrir("Ajouter à une liste de travail");
    await utilisateur.click(within(modale()).getByRole("radio", { name: "Ma liste" }));
    await utilisateur.type(within(modale()).getByLabelText("Annotation"), "Suivre la CRP");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter à la liste" }));

    // Assert
    expect(await screen.findByText("L'usager a été ajouté à la liste.")).toBeInTheDocument();
    expect(listesTravail.appels).toContain("inscrire l-perso p-1 false");
  });

  it("annonce un usager déjà présent dans la liste choisie", async () => {
    // Arrange
    const memoire = suivi();
    memoire.inscrireUsager = () => Promise.reject(new ErreurApi(409, "suivi.liste-travail.usager-deja-inscrit"));
    const { utilisateur } = await ouvrir("Ajouter à une liste de travail", memoire);
    await utilisateur.click(within(modale()).getByRole("radio", { name: "Ma liste" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Ajouter à la liste" }));

    // Assert
    expect(await within(modale()).findByText("Cet usager figure déjà dans cette liste.")).toBeInTheDocument();
  });

  it("dit qu'aucune liste n'existe encore", async () => {
    // Arrange
    const { utilisateur } = rendre(new ListesTravailMemoire());

    // Act
    await utilisateur.click(await within(await section()).findByRole("button", { name: "Ajouter à une liste de travail" }));

    // Assert
    expect(await within(modale()).findByText(/Aucune liste de travail/)).toBeInTheDocument();
  });

  it("ne propose que l'ajout sans la permission de transférer", async () => {
    // Arrange
    rendre(listesGarnies(), [GERER]);

    // Act
    const zone = await section();

    // Assert
    expect(within(zone).queryByRole("button", { name: "Prendre en charge le suivi" })).not.toBeInTheDocument();
    expect(await within(zone).findByRole("button", { name: "Ajouter à une liste de travail" })).toBeInTheDocument();
  });

  it("n'affiche pas la section sans permission de suivi", async () => {
    // Arrange
    rendre(listesGarnies(), []);

    // Act
    await screen.findByRole("heading", { name: /Tremblay/ });

    // Assert
    expect(screen.queryByRole("region", { name: "Suivi de l'usager" })).not.toBeInTheDocument();
  });

  it("annonce un échec de lecture du suivi", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.lireSuivi = () => Promise.reject(new ErreurApi(404, "suivi.patient-introuvable"));
    rendre(memoire);

    // Act
    const zone = await section();

    // Assert
    expect(await within(zone).findByText("Cet usager est introuvable.")).toBeInTheDocument();
  });

  it.each(["Transférer le suivi", "Ajouter à une liste de travail"])("ferme la modale « %s » sans rien écrire", async (bouton) => {
    // Arrange
    const { utilisateur, listesTravail } = await ouvrir(bouton);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(listesTravail.appels).toEqual([]);
  });

  it("annonce l'échec de lecture des listes proposées à l'ajout", async () => {
    // Arrange
    const memoire = listesGarnies();
    memoire.listerListes = () => Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
    const { utilisateur } = rendre(memoire);

    // Act
    await utilisateur.click(await within(await section()).findByRole("button", { name: "Ajouter à une liste de travail" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
  });
});
