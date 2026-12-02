import { useId, type ReactNode } from "react";

interface Proprietes {
  readonly libelle: string;
  /** Message de refus (déjà traduit) : affiché sous le champ et relié à lui (3.3.1). */
  readonly message: string | undefined;
  readonly aide?: string;
  readonly children: (attributs: { readonly id: string; readonly "aria-invalid": boolean; readonly "aria-describedby"?: string }) => ReactNode;
}

/** Champ libellé d'un critère de rapport : l'aide et le refus éventuel sont reliés au contrôle par `aria-describedby`. */
export function ChampCritere({ libelle, message, aide, children }: Proprietes) {
  const id = useId();
  const descriptions = [aide === undefined ? null : `${id}-aide`, message === undefined ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      {children({ id, "aria-invalid": message !== undefined, ...(descriptions === "" ? {} : { "aria-describedby": descriptions }) })}
      {message !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{message}</p>}
    </div>
  );
}
