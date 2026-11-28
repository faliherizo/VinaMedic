import { useTranslation } from "react-i18next";

interface Proprietes {
  /** Texte lu par les technologies d'assistance à la place du tiret (clé de traduction). */
  readonly explication: string;
}

/** Valeur absente : un tiret visible, doublé d'un texte qui dit pourquoi (jamais une cellule vide ni un zéro trompeur). */
export function ValeurAbsente({ explication }: Proprietes) {
  const { t } = useTranslation();
  return (
    <>
      <span aria-hidden="true">{t("consommation.tiret")}</span>
      <span className="visuellement-masque">{t(explication)}</span>
    </>
  );
}
