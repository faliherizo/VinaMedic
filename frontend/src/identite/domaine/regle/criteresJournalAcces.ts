import { NATURES_ACCES, type CriteresJournalAcces, type NatureAcces } from "../modele/JournalAcces";

const NATURES: ReadonlySet<string> = new Set(NATURES_ACCES);

function estNature(valeur: string): valeur is NatureAcces {
  return NATURES.has(valeur);
}

/** Critères lus de l'URL : une nature inconnue est ignorée (lien ancien ou modifié à la main), le serveur valide le reste. */
export function criteresDepuisUrl(parametres: URLSearchParams): CriteresJournalAcces {
  return { natures: parametres.getAll("nature").filter(estNature), sujet: parametres.get("sujet") ?? "",
    debut: parametres.get("debut") ?? "", fin: parametres.get("fin") ?? "" };
}

/** Critères → paramètres d'URL et de requête : une valeur vide n'est pas portée. */
export function parametresDesCriteres(criteres: CriteresJournalAcces): URLSearchParams {
  const parametres = new URLSearchParams();
  criteres.natures.forEach((nature) => { parametres.append("nature", nature); });
  Object.entries({ sujet: criteres.sujet, debut: criteres.debut, fin: criteres.fin })
    .filter(([, valeur]) => valeur.trim() !== "").forEach(([nom, valeur]) => { parametres.set(nom, valeur.trim()); });
  return parametres;
}
