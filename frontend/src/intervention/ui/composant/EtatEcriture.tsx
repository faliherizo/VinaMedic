import { useTranslation } from "react-i18next";
import type { ConflitVersion } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";

interface Proprietes {
  readonly conflit: ConflitVersion | null;
  readonly erreur: Error | null;
  readonly erreurRelecture: Error | null;
  readonly enRechargement: boolean;
  readonly estRelue: boolean;
  readonly onRecharger: () => void;
}

/**
 * Issue d'une écriture dans une modale : conflit de version nommant l'auteur (avec rechargement), autre refus, échec de la
 * relecture ; une région `status` toujours présente annonce la version rechargée sans déplacer le focus (WCAG 4.1.3).
 */
export function EtatEcriture({ conflit, erreur, erreurRelecture, enRechargement, estRelue, onRecharger }: Proprietes) {
  const { t } = useTranslation();
  return (
    <>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={enRechargement} onRecharger={onRecharger} />}
      {erreur !== null && conflit === null && <AlerteErreur erreur={erreur} />}
      {erreurRelecture !== null && <AlerteErreur erreur={erreurRelecture} />}
      <div role="status">{estRelue && <p>{t("commun.conflit.recharge")}</p>}</div>
    </>
  );
}
