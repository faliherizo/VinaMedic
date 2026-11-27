import { useTranslation } from "react-i18next";
import type { ChoixDose, Ddd } from "../../domaine/modele/Antimicrobien";
import { libelleOption } from "../../domaine/regle/libelleOption";
import { DateLongue } from "./DateLongue";

interface Proprietes {
  readonly ddd: Ddd;
  readonly choix: ChoixDose;
  readonly estDatee?: boolean;
}

/** DDD lisible dans la langue de l'interface (« Intraveineuse : 12,5 g »), voie et unité nommées par leurs catalogues. */
export function ValeurDdd({ ddd, choix, estDatee = false }: Proprietes) {
  const { t, i18n } = useTranslation();
  const valeurs = { voie: libelleOption(choix.voies, ddd.voie, i18n.language),
    quantite: new Intl.NumberFormat(i18n.language).format(ddd.quantite), unite: libelleOption(choix.unites, ddd.unite, i18n.language) };
  if (!estDatee) return <>{t("pharmacie.ddd.valeur", valeurs)}</>;
  return <>{t("pharmacie.ddd.datee", valeurs)} <DateLongue iso={ddd.effetDu} /></>;
}
