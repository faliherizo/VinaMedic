import { useTranslation } from "react-i18next";
import type { Ddd } from "../../domaine/modele/Antimicrobien";

interface Proprietes {
  readonly ddd: Ddd;
  readonly estDatee?: boolean;
}

/** DDD lisible dans la langue de l'interface (« IV : 12,5 g »), datée dans l'historique. */
export function ValeurDdd({ ddd, estDatee = false }: Proprietes) {
  const { t, i18n } = useTranslation();
  const valeurs = { voie: ddd.voie, quantite: new Intl.NumberFormat(i18n.language).format(ddd.quantite), unite: ddd.unite,
    date: ddd.effetDu };
  return <>{estDatee ? t("pharmacie.ddd.datee", valeurs) : t("pharmacie.ddd.valeur", valeurs)}</>;
}
