import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

/** Refus que le serveur a nommé sur un critère sans champ unique (période, type, regroupement, filtres) : dit quoi corriger (3.3.3). */
export function MessageServeur({ erreur, champ }: { readonly erreur: unknown; readonly champ: string }) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(champ) : undefined;
  return code === undefined ? null : <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>;
}
