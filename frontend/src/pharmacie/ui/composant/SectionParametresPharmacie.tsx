import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { ParametresPharmacie } from "../../domaine/modele/Antimicrobien";

interface Proprietes {
  readonly parametres: ParametresPharmacie;
  /** Absent sans `pharmacie.administrer` : la commande de modification n'est pas proposée. */
  readonly onModifier?: () => void;
}

/**
 * Catalogues désignés pour les voies et les unités (un catalogue non désigné est dit « aucun » : aucune DDD possible) et pour les
 * médicaments de la source (VM-04 : sans lui, une administration reçue est mise en quarantaine).
 */
export function SectionParametresPharmacie({ parametres, onModifier }: Proprietes) {
  const { t, i18n } = useTranslation();
  const nom = (id: string | null) => {
    const catalogue = parametres.catalogues.find((candidat) => candidat.id === id);
    if (catalogue === undefined) return t("pharmacie.parametres.aucun");
    return `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`;
  };
  return (
    <section aria-labelledby="titre-parametres-pharmacie">
      <h2 id="titre-parametres-pharmacie">{t("pharmacie.parametres.titre")}</h2>
      <dl>
        <dt>{t("pharmacie.parametres.voies")}</dt>
        <dd>{nom(parametres.catalogueVoiesId)}</dd>
        <dt>{t("pharmacie.parametres.unites")}</dt>
        <dd>{nom(parametres.catalogueUnitesId)}</dd>
        <dt>{t("pharmacie.parametres.medicaments")}</dt>
        <dd>{nom(parametres.catalogueMedicamentsId)}</dd>
      </dl>
      {onModifier !== undefined && <button type="button" onClick={onModifier}>{t("pharmacie.parametres.modifier")}</button>}
    </section>
  );
}
