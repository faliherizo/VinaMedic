import {
  ADRESSE_API, approuverPremiereVersion, creerAntimicrobien, creerConnecteur, creerCorrespondance, creerPatient, creerRegleDepistage,
  creerValeur, envoyerHl7, jeton, placerSousSurveillance, valeurUnique,
} from "./api";
import { messageHl7, VM04, VM10 } from "./donnees";
import { expect, type APIRequestContext, type Page } from "./session";

/** Jour courant en heure locale : AAAA-MM-JJ (API) et AAAAMMJJ, AAAAMMJJHHMM (HL7). */
export function maintenant(): { readonly iso: string; readonly jour: string; readonly moment: string } {
  const instant = new Date();
  const deux = (valeur: number) => String(valeur).padStart(2, "0");
  const iso = `${String(instant.getFullYear())}-${deux(instant.getMonth() + 1)}-${deux(instant.getDate())}`;
  const jour = iso.replaceAll("-", "");
  return { iso, jour, moment: `${jour}${deux(instant.getHours())}${deux(instant.getMinutes())}` };
}

/** Alerte émise pour un usager propre au tir : libellé de sa règle (unique) et identifiant de l'usager. */
export interface AlerteEmise {
  readonly libelle: string;
  readonly patientId: string;
}

/**
 * Arrange de bout en bout, par l'API (même chemin que VM-10) : molécule propre au tir placée sous surveillance et traduite depuis
 * GespharX, règle « molécule sous surveillance » approuvée par une autre personne, usager, puis administration RAS^O17 reçue.
 * Le dépistage est différé (boîte d'envoi, ADR 0048) : l'alerte paraît quelques secondes plus tard.
 */
export async function emettreAlerte(request: APIRequestContext): Promise<AlerteEmise> {
  const jour = maintenant();
  const code = valeurUnique(VM10.antimicrobien.gabaritCode);
  const antimicrobien = await creerAntimicrobien(request, VM10.tenant, { code, libelle: VM10.antimicrobien.libelle, abreviation: code,
    codeAtc: VM10.antimicrobien.codeAtc });
  await placerSousSurveillance(request, VM10.tenant, antimicrobien, jour.iso);
  const cible = { api: request, tenant: VM10.tenant, catalogue: VM10.medicament.catalogueMedicaments };
  const valeur = await creerValeur(cible, code, VM10.antimicrobien.libelle);
  const medicament = valeurUnique(VM10.medicament.gabaritCodeSource);
  await creerCorrespondance(cible, { systemeSource: VM04.connecteur.systemeSource, codeSource: medicament }, valeur);
  const libelle = `${VM10.regle.libelle} ${code}`;
  const regle = await creerRegleDepistage(request, VM10.tenant, { code: valeurUnique(VM10.regle.gabaritCode), libelles: { "fr-CA": libelle },
    strategie: VM10.regle.strategie, parametres: { molecules: code, fenetreJours: VM10.regle.fenetreJours }, priorite: VM10.regle.priorite,
    effetDu: jour.iso, suggestion: { "fr-CA": VM10.regle.suggestion }, delaiRearmementJours: 7 });
  await approuverPremiereVersion(request, VM10.tenant, VM10.approbateur, regle);
  const connecteur = valeurUnique(VM04.connecteur.gabaritCode);
  await creerConnecteur(request, VM04.tenant, { code: connecteur, nom: VM04.connecteur.nom, systemeSource: VM04.connecteur.systemeSource,
    installationId: VM04.connecteur.installationId, typeDossier: VM04.connecteur.typeDossier });
  const patient = await creerPatient(request, VM04.tenant, VM04.patient);
  const reponse = await envoyerHl7(request, VM04.tenant, connecteur, messageHl7(VM04.message, { ...jour,
    controle: valeurUnique(VM04.gabarits.controle), medicament, dossier: patient.valeurs[0] ?? "", nom: patient.nom,
    prenom: VM04.patient.prenom, naissance: VM04.patient.dateNaissance.replaceAll("-", ""),
    ordonnance: valeurUnique(VM04.gabarits.ordonnance), ordre: valeurUnique(VM04.gabarits.ordre) }));
  expect(await reponse.json()).toMatchObject({ statut: VM10.attendus.traite });
  return { libelle, patientId: patient.id };
}

/**
 * Ouvre un écran une fois la ligne attendue visible : la liste ne se rafraîchit pas d'elle-même, l'écran est rechargé jusqu'à ce
 * que la ligne paraisse (dépistage différé).
 */
export async function ouvrirJusquALaLigne(page: Page, chemin: string, texte: string): Promise<void> {
  await expect(async () => {
    await page.goto(chemin);
    await expect(page.getByRole("row").filter({ hasText: texte })).toBeVisible({ timeout: 3_000 });
  }).toPass({ timeout: 30_000 });
}

/** Intervention consignée par l'API, hors alerte, pour un usager (Arrange, VM-12) ; rend son identifiant. */
export async function consignerIntervention(api: APIRequestContext, tenant: string,
  intervention: { readonly patientId: string; readonly type: string; readonly recommandation: string }): Promise<string> {
  const reponse = await api.post(`${ADRESSE_API}/api/v1/intervention/interventions`, { headers: { Authorization: `Bearer ${jeton(tenant)}` },
    data: { ...intervention, alerteId: null, resultat: null } });
  if (reponse.status() !== 201) throw new Error(`Consignation refusée : ${String(reponse.status())} ${await reponse.text()}`);
  return ((await reponse.json()) as { id: string }).id;
}
