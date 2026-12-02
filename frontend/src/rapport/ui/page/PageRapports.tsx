import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useExecutionModele, useModelesRapport, useRapport, useTypesRapport } from "../../application/cas-utilisation/useRapports";
import type { CriteresRapport, ModeleRapport } from "../../domaine/modele/Rapport";
import { criteresDepuisUrl, erreursDesCriteres, parametresDesCriteres, trenteDerniersJours, type ErreurCriteres }
  from "../../domaine/regle/criteres";
import { criteresDuModele } from "../../domaine/regle/modeles";
import { ChampCritere } from "../composant/ChampCritere";
import { FormulaireRapport } from "../composant/FormulaireRapport";
import { ResultatsRapport } from "../composant/ResultatsRapport";

/** Messages par champ : refus prévus par l'écran, sinon ceux que l'API a renvoyés en nommant le champ (400). */
function useMessages(erreursSaisie: readonly ErreurCriteres[], erreurServeur: unknown): Readonly<Record<string, string>> {
  const { t } = useTranslation();
  const serveur = erreurServeur instanceof ErreurApi ? erreurServeur.erreurs : [];
  return Object.fromEntries([
    ...serveur.map((erreur) => [erreur.champ, t(`commun.erreur.${erreur.code}`, { defaultValue: t("rapport.erreur.critereRefuse") })]),
    ...erreursSaisie.map((erreur) => [erreur.champ, t(`rapport.erreur.${erreur.code}`)]),
  ]) as Readonly<Record<string, string>>;
}

/** Rapports préconfigurés du tenant : en choisir un l'exécute sur sa période résolue au jour (EF-05). */
function ChoixModele({ modeles, choisi, onExecuter }: { readonly modeles: readonly ModeleRapport[]; readonly choisi: string;
  readonly onExecuter: (id: string) => void }) {
  const { t, i18n } = useTranslation();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onExecuter(valeurDuChamp(new FormData(evenement.currentTarget), "modele"));
  };
  return (
    <form noValidate onSubmit={soumettre} aria-labelledby="modeles-rapport-titre">
      <h2 id="modeles-rapport-titre">{t("rapport.preconfigures.titre")}</h2>
      <ChampCritere libelle={t("rapport.preconfigures.modele")} message={undefined}>
        {(attributs) => (
          <select {...attributs} name="modele" defaultValue={choisi}>
            {modeles.map((modele) => <option key={modele.id} value={modele.id}>{libelleTraduit(modele.libelles, i18n.language, modele.code)}</option>)}
          </select>
        )}
      </ChampCritere>
      <div className="actions"><button type="submit">{t("rapport.preconfigures.executer")}</button></div>
    </form>
  );
}

function ResultatsModele({ modele }: { readonly modele: ModeleRapport }) {
  const [aujourdhui] = useState(() => new Date());
  return <ResultatsRapport requete={useExecutionModele(modele.id)} criteres={criteresDuModele(modele, aujourdhui)} />;
}

function ResultatsAdHoc({ criteres }: { readonly criteres: CriteresRapport }) {
  return <ResultatsRapport requete={useRapport(criteres, true)} criteres={criteres} />;
}

/** Critères ad hoc portés par l'adresse : refus prévus par l'écran seulement après une demande (un type présent). */
function useCriteresDeLAdresse(parametres: URLSearchParams) {
  const [parDefaut] = useState(() => trenteDerniersJours(new Date()));
  const criteres = criteresDepuisUrl(parametres, parDefaut);
  const estSoumis = parametres.has("type");
  const erreurs = estSoumis ? erreursDesCriteres(criteres) : [];
  const messages = useMessages(erreurs, useRapport(criteres, false).error);
  return { criteres, messages, estDemande: estSoumis && erreurs.length === 0 };
}

/** Rapports préconfigurés proposés à l'exécution, et les résultats de celui choisi par l'adresse (`modele`). */
function SectionPreconfigures({ choisi, onExecuter }: { readonly choisi: string | null; readonly onExecuter: (id: string) => void }) {
  const modeles = useModelesRapport();
  const modele = modeles.data?.find((candidat) => candidat.id === choisi);
  if (modeles.isError) return <AlerteErreur erreur={modeles.error} />;
  if (!modeles.isSuccess || modeles.data.length === 0) return null;
  return (
    <>
      <ChoixModele modeles={modeles.data} choisi={modele?.id ?? ""} onExecuter={onExecuter} />
      {modele !== undefined && <ResultatsModele key={modele.id} modele={modele} />}
    </>
  );
}

/**
 * Rapports (VM-15, EF-04 à EF-07) : un rapport préconfiguré, ou un rapport ad hoc composé (type, période, filtres combinés à valeurs
 * multiples, regroupement), produits en temps réel ; les critères sont portés par l'adresse de l'écran.
 */
export function PageRapports() {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const types = useTypesRapport();
  const { criteres, messages, estDemande } = useCriteresDeLAdresse(parametres);
  return (
    <main>
      <h1>{t("rapport.titre")}</h1>
      <p>{t("rapport.explication")}</p>
      <SectionPreconfigures choisi={parametres.get("modele")} onExecuter={(id) => { setParametres(new URLSearchParams({ modele: id })); }} />
      {types.isError && <AlerteErreur erreur={types.error} />}
      {types.isSuccess && <FormulaireRapport key={parametres.toString()} types={types.data} criteres={criteres} messages={messages}
        onProduire={(suivants) => { setParametres(new URLSearchParams(parametresDesCriteres(suivants) as [string, string][])); }} />}
      {estDemande && <ResultatsAdHoc criteres={criteres} />}
    </main>
  );
}
