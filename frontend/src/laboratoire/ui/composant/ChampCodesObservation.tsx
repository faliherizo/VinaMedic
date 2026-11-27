import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface Proprietes {
  readonly libelle: string;
  readonly aide: string;
  readonly nom: string;
  readonly valeurInitiale: string;
  readonly erreur: unknown;
}

/** Zone de saisie des codes d'observation, préremplie ; l'erreur de l'API est reliée au champ (WCAG 3.3.1). */
export function ChampCodesObservation({ libelle, aide, nom, valeurInitiale, erreur }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const descriptions = [`${id}-aide`, ...(code === undefined ? [] : [`${id}-erreur`])].join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <p id={`${id}-aide`}>{aide}</p>
      <textarea id={id} name={nom} rows={3} defaultValue={valeurInitiale} aria-invalid={code !== undefined}
        aria-describedby={descriptions} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
