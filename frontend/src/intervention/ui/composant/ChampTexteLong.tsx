import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  readonly erreur: unknown;
  readonly aide?: string;
  /** Texte à l'ouverture (ex. la version courante d'une note à reprendre). */
  readonly valeurInitiale?: string;
  readonly lignes?: number;
}

/**
 * Zone de texte libellée (recommandation, commentaire, motif) : l'erreur renvoyée par l'API pour ce champ est affichée dessous,
 * reliée par `aria-describedby` et signalée par `aria-invalid` (WCAG 3.3.1).
 */
export function ChampTexteLong({ libelle, nom, erreur, aide, valeurInitiale, lignes = 3 }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [aide === undefined ? null : `${id}-aide`, code === undefined ? null : `${id}-erreur`].filter(Boolean);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      <textarea id={id} name={nom} rows={lignes} defaultValue={valeurInitiale} aria-invalid={code !== undefined}
        aria-describedby={descriptions.length > 0 ? descriptions.join(" ") : undefined} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
