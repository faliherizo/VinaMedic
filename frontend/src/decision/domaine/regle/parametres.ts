import type { ParametreStrategie, Strategie } from "../modele/Decision";

/** Préfixe des champs de paramètres dans le formulaire : `parametres.<nom>`, comme le chemin des erreurs du serveur. */
export const PREFIXE_PARAMETRE = "parametres.";

/** Type du champ de saisie d'un paramètre : nombre pour un entier ou un décimal, texte sinon (codes séparés par des virgules). */
export function typeDeChamp(parametre: ParametreStrategie): "number" | "text" {
  return parametre.type === "ENTIER" || parametre.type === "DECIMAL" ? "number" : "text";
}

/** Valeurs saisies des paramètres de la stratégie (texte tel quel ; une valeur vide est absente pour le serveur). */
export function parametresSaisis(strategie: Strategie | undefined, valeur: (nom: string) => string): Readonly<Record<string, string>> {
  if (strategie === undefined) return {};
  const saisies = strategie.parametres.map((parametre): readonly [string, string] =>
    [parametre.nom, valeur(`${PREFIXE_PARAMETRE}${parametre.nom}`).trim()]);
  return Object.fromEntries(saisies.filter(([, saisie]) => saisie !== ""));
}

/** Paramètres d'une version, lisibles : « nom = valeur » séparés par des points-virgules. */
export function resumeParametres(parametres: Readonly<Record<string, string>>): string {
  return Object.entries(parametres).map(([nom, valeur]) => `${nom} = ${valeur}`).join(" ; ");
}
