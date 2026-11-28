import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useConsommation } from "../../application/cas-utilisation/useConsommation";
import type { FiltresConsommation } from "../../domaine/modele/Consommation";
import { erreursDesFiltres, filtresDepuisUrl, parametresDesFiltres } from "../../domaine/regle/filtres";
import { moisPrecedentComplet } from "../../domaine/regle/periode";
import { FormulaireFiltres } from "../composant/FormulaireFiltres";
import { ResultatsConsommation } from "../composant/ResultatsConsommation";

/** Messages par filtre : refus prévus par l'écran, sinon ceux que l'API a renvoyés en nommant le filtre (400). */
function useMessagesParFiltre(erreursSaisie: ReturnType<typeof erreursDesFiltres>, erreurServeur: unknown): Readonly<Record<string, string>> {
  const { t } = useTranslation();
  const serveur = erreurServeur instanceof ErreurApi ? erreurServeur.erreurs : [];
  return Object.fromEntries([
    ...serveur.map((erreur) => [erreur.champ, t(`commun.erreur.${erreur.code}`, { defaultValue: t("consommation.erreur.filtreRefuse") })]),
    ...erreursSaisie.map((erreur) => [erreur.champ, t(`consommation.erreur.${erreur.code}`)]),
  ]) as Readonly<Record<string, string>>;
}

/**
 * Consommation des antimicrobiens (VM-07, CA-9) : filtres combinés à valeurs multiples portés par l'URL (EF-04), période proposée par
 * défaut (le mois précédent), DDD, DOT et LOT pour 1 000 jours-présence avec numérateurs et dénominateur, non calculables signalés.
 */
export function PageConsommation() {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const [parDefaut] = useState(() => moisPrecedentComplet(new Date()));
  const filtres = filtresDepuisUrl(parametres, parDefaut);
  const erreurs = erreursDesFiltres(filtres);
  const consommation = useConsommation(filtres, erreurs.length === 0);
  const messages = useMessagesParFiltre(erreurs, consommation.error);
  const appliquer = (suivants: FiltresConsommation) => { setParametres(new URLSearchParams(parametresDesFiltres(suivants))); };
  return (
    <main>
      <h1>{t("consommation.titre")}</h1>
      <p>{t("consommation.explication")}</p>
      <FormulaireFiltres key={parametres.toString()} filtres={filtres} messages={messages}
        onAppliquer={appliquer} />
      {erreurs.length === 0 && <ResultatsConsommation requete={consommation} onChangerPage={(page) => { appliquer({ ...filtres, page }); }} />}
    </main>
  );
}
