import { useId } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

/** Longueur maximale d'une annotation (VM-09, CA-3), rappelée à la saisie et vérifiée par le serveur. */
export const ANNOTATION_MAXIMALE = 1000;

interface Proprietes {
  readonly erreur: unknown;
  readonly valeurInitiale: string;
}

/** Annotation d'un usager : zone de texte libellée, longueur annoncée, erreur du serveur reliée au champ (WCAG 3.3.1). */
export function ChampAnnotation({ erreur, valeurInitiale }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("annotation") : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("listesTravail.annotation.libelle")}</label>
      <p id={`${id}-aide`}>{t("listesTravail.annotation.aide", { maximum: ANNOTATION_MAXIMALE })}</p>
      <textarea id={id} name="annotation" rows={4} maxLength={ANNOTATION_MAXIMALE} defaultValue={valeurInitiale}
        aria-invalid={code !== undefined} aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}
