import { useId, type InputHTMLAttributes } from "react";

interface Proprietes extends Omit<InputHTMLAttributes<HTMLInputElement>, "id" | "name"> {
  readonly libelle: string;
  readonly nom: string;
  readonly aide?: string | undefined;
  /** Message traduit qui dit quoi corriger ; le champ est alors signalé invalide (3.3.1, 3.3.3). */
  readonly message?: string | undefined;
}

/** Champ libellé, aide et message d'erreur reliés par `aria-describedby`. */
export function ChampSaisie({ libelle, nom, aide, message, ...attributs }: Proprietes) {
  const id = useId();
  const descriptions = [aide === undefined ? null : `${id}-aide`, message === undefined ? null : `${id}-erreur`].filter(Boolean);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      {aide !== undefined && <p id={`${id}-aide`}>{aide}</p>}
      <input {...attributs} id={id} name={nom} aria-invalid={message !== undefined}
        aria-describedby={descriptions.length > 0 ? descriptions.join(" ") : undefined} />
      {message !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{message}</p>}
    </div>
  );
}
