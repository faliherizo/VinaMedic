import { useTranslation } from "react-i18next";
import { Indicateur } from "../../../commun/ui/composant/Indicateurs";
import { useConnecteurs, useExceptions } from "../../application/cas-utilisation/useLecturesIntegration";

/** Messages reçus en exception, à traiter (UI-01, UI-09). */
export function IndicateurExceptions() {
  const { t } = useTranslation();
  const exceptions = useExceptions(1);
  return <Indicateur libelle={t("integration.indicateur.exceptions")} valeur={exceptions.isError ? null : exceptions.data?.total}
    precision={t("integration.indicateur.exceptionsPrecision")} />;
}

/** Flux surveillés : connecteurs actifs du tenant (UI-09). */
export function IndicateurConnecteursActifs() {
  const { t } = useTranslation();
  const connecteurs = useConnecteurs();
  return <Indicateur libelle={t("integration.indicateur.connecteurs")}
    valeur={connecteurs.isError ? null : connecteurs.data?.filter((connecteur) => connecteur.estActif).length}
    precision={t("integration.indicateur.connecteursPrecision")} />;
}
