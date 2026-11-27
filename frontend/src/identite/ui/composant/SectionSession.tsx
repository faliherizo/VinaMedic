import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDefinirDelaiInactivite } from "../../application/cas-utilisation/useCommandesAcces";
import { useDelaiInactiviteAdministre } from "../../application/cas-utilisation/useLecturesAcces";

/** Fin de session après inactivité (B.8.3, ST-25, UI-77) : délai du tenant, de 5 à 480 minutes. */
export function SectionSession() {
  const { t } = useTranslation();
  const delai = useDelaiInactiviteAdministre();
  const definition = useDefinirDelaiInactivite();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const saisie = valeurDuChamp(new FormData(evenement.currentTarget), "inactiviteMinutes").trim();
    definition.mutate(saisie === "" ? null : Number(saisie));
  };
  return (
    <section aria-labelledby="titre-session">
      <h2 id="titre-session">{t("identite.session.titre")}</h2>
      <p>{t("identite.session.explication")}</p>
      {delai.isError && <AlerteErreur erreur={delai.error} />}
      {delai.data !== undefined && (
        <form onSubmit={enregistrer} noValidate key={delai.data}>
          {definition.isError && <AlerteErreur erreur={definition.error} />}
          {definition.isSuccess && <p role="status">{t("identite.session.enregistre")}</p>}
          <ChampFormulaire libelle={t("identite.session.inactivite")} nom="inactiviteMinutes" type="number" erreur={definition.error}
            aide={t("identite.session.aide")} valeurInitiale={String(delai.data)} />
          <button type="submit" disabled={definition.isPending}>{t("identite.session.enregistrer")}</button>
        </form>
      )}
    </section>
  );
}
