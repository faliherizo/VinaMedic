import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";

const REQUETE_INVALIDE = 400;

/**
 * Refus du calcul, annoncé aux technologies d'assistance. Un 400 nomme chaque filtre fautif et dit quoi corriger (3.3.1, 3.3.3) ;
 * tout autre refus (périmètre trop large, accès) est traduit depuis son code, jamais depuis le texte du serveur.
 */
export function ErreurCalculCumul({ erreur }: { readonly erreur: unknown }) {
  const { t } = useTranslation();
  if (!(erreur instanceof ErreurApi) || erreur.statut !== REQUETE_INVALIDE || erreur.erreurs.length === 0) {
    return <AlerteErreur erreur={erreur} />;
  }
  return (
    <div role="alert" className="alerte-erreur">
      <p><strong>{t("microbiologie.cumul.refus.titre")}</strong></p>
      <ul>
        {erreur.erreurs.map(({ champ, code }) => (
          <li key={`${champ}-${code}`}>
            {t("microbiologie.cumul.refus.filtre", {
              filtre: t(`microbiologie.cumul.filtres.${champ}`, { defaultValue: champ }),
              message: t(`commun.erreur.${code}`, { defaultValue: t("commun.erreur.commun.validation.invalide") }),
            })}
          </li>
        ))}
      </ul>
    </div>
  );
}
