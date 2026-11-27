import { useId } from "react";

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  /** Jeton d'autoremplissage (« off » pour un code d'organisation, que rien ne doit deviner) : le gestionnaire de mots de passe reconnaît le champ (WCAG 1.3.5, ASVS V6.2.7). */
  readonly autocomplete: "off" | "username" | "current-password" | "new-password";
  readonly valeurInitiale?: string | undefined;
  /** Identifiants des textes qui décrivent le champ (règles annoncées, erreur). */
  readonly decritPar?: string | undefined;
  readonly estInvalide?: boolean;
}

/**
 * Champ des écrans de connexion, libellé lié : un mot de passe est masqué, mais le collage n'est jamais bloqué (WCAG 3.3.8) ; aucune
 * correction ni majuscule automatique ne vient altérer un identifiant ou un code.
 */
export function ChampConnexion({ libelle, nom, autocomplete, valeurInitiale, decritPar, estInvalide = false }: Proprietes) {
  const id = useId();
  const estSecret = autocomplete === "current-password" || autocomplete === "new-password";
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <input id={id} name={nom} type={estSecret ? "password" : "text"} autoComplete={autocomplete} autoCapitalize="none"
        autoCorrect="off" spellCheck={false} required defaultValue={valeurInitiale} aria-describedby={decritPar}
        aria-invalid={estInvalide} />
    </div>
  );
}
