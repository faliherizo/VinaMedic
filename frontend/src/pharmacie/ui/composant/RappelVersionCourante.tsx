import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";

interface Proprietes {
  /** Description de la version courante rechargée après une édition concurrente ; `null` tant qu'aucune ne l'a été. */
  readonly texte: string | null;
}

/**
 * Rappel de la version courante rechargée (EF-03, ADR 0040). La région `status` existe dès l'ouverture, afin que le texte injecté
 * soit annoncé ; le rappel reçoit le focus à son apparition, le bouton qui l'avait disparaissant avec l'alerte (WCAG 2.4.3).
 */
export function RappelVersionCourante({ texte }: Proprietes) {
  const { t } = useTranslation();
  const zone = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (texte !== null) zone.current?.focus();
  }, [texte]);
  return (
    <div role="status">
      {texte !== null && (
        <div ref={zone} tabIndex={-1}>
          <p>{t("commun.conflit.recharge")}</p>
          <p>{texte}</p>
        </div>
      )}
    </div>
  );
}
