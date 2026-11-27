import { useTranslation } from "react-i18next";

interface Proprietes {
  readonly iso: string;
}

/**
 * Date du calendrier (AAAA-MM-JJ) écrite selon la langue de l'interface (« 1 janvier 2026 », « January 1, 2026 ») ; lue en UTC
 * pour que le fuseau du poste ne la décale jamais d'un jour.
 */
export function DateLongue({ iso }: Proprietes) {
  const { i18n } = useTranslation();
  const format = new Intl.DateTimeFormat(i18n.language, { dateStyle: "long", timeZone: "UTC" });
  return <time dateTime={iso}>{format.format(new Date(`${iso}T00:00:00Z`))}</time>;
}
