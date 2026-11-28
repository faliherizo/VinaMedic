import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Navigate, useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useAntibiogrammeCumule, useExporterAntibiogrammeCumule } from "../../application/cas-utilisation/useAntibiogrammeCumule";
import { useParametresCumul } from "../../application/cas-utilisation/useParametresCumul";
import type { AntibiogrammeCumule, FiltresCumul, FormatExportCumul, ParametresCumul } from "../../domaine/modele/AntibiogrammeCumule";
import { estSansPeriode, filtresDesParametres, periodeParDefaut, requeteDesFiltres } from "../../domaine/regle/filtresCumul";
import { estVide, formaterDate } from "../../domaine/regle/grilleCumulee";
import { ErreurCalculCumul } from "../composant/ErreurCalculCumul";
import { FiltresAntibiogrammeCumule } from "../composant/FiltresAntibiogrammeCumule";
import { TableauAntibiogrammeCumule } from "../composant/TableauAntibiogrammeCumule";
import { ModaleParametresCumul } from "../modale/ModaleParametresCumul";

const FORMATS: readonly FormatExportCumul[] = ["csv", "xlsx"];

interface Proprietes {
  /** `microbiologie.cumul.exporter` : sans elle, aucun bouton d'export (le serveur refuse de toute façon). */
  readonly peutExporter: boolean;
  /** `microbiologie.cumul.parametrer` : sans elle, aucun bouton « Paramètres ». */
  readonly peutParametrer: boolean;
}

/** Export CSV ou Excel du calcul affiché : mêmes filtres, fichier nommé par le serveur. */
function Exports({ filtres }: { readonly filtres: FiltresCumul }) {
  const { t } = useTranslation();
  const exporter = useExporterAntibiogrammeCumule();
  const enregistrer = useEnregistrerFichier();
  return (
    <>
      <div className="actions">
        {FORMATS.map((format) => (
          <button key={format} type="button" disabled={exporter.isPending}
            onClick={() => { exporter.mutate({ filtres, format }, { onSuccess: enregistrer }); }}>{t(`microbiologie.cumul.export.${format}`)}</button>
        ))}
      </div>
      {exporter.isError && <AlerteErreur erreur={exporter.error} />}
    </>
  );
}

/** Rappel des règles appliquées (seuil, premier isolat CLSI M39), puis le tableau ; un périmètre sans isolat est dit tel. */
function Resultat({ cumul, filtres, peutExporter }: { readonly cumul: AntibiogrammeCumule; readonly filtres: FiltresCumul;
  readonly peutExporter: boolean; }) {
  const { t, i18n } = useTranslation();
  return (
    <section aria-labelledby="titre-resultat-cumul">
      <h2 id="titre-resultat-cumul">{t("microbiologie.cumul.resultat")}</h2>
      <p>{t("microbiologie.cumul.resume", { du: formaterDate(cumul.du, i18n.language), au: formaterDate(cumul.au, i18n.language),
        count: cumul.premiersIsolats })}</p>
      <ul className="rappels-cumul">
        <li>{t("microbiologie.cumul.rappel.seuil", { count: cumul.seuilMinimal })}</li>
        <li>{t("microbiologie.cumul.rappel.premierIsolat")}</li>
      </ul>
      {peutExporter && <Exports filtres={filtres} />}
      {estVide(cumul) ? <p>{t("microbiologie.cumul.vide")}</p> : <TableauAntibiogrammeCumule cumul={cumul} />}
    </section>
  );
}

/**
 * Bouton « Paramètres » et sa modale, ouverte sur la version lue à l'ouverture : une relecture (après un conflit) ne réécrit pas la
 * saisie en cours, seule la version d'écriture change.
 */
function Parametres() {
  const { t } = useTranslation();
  const parametres = useParametresCumul();
  const [lus, setLus] = useState<ParametresCumul | null>(null);
  const donnees = parametres.data;
  const libelle = t("microbiologie.cumul.parametres.ouvrir");
  return (
    <>
      <div className="actions">
        {donnees === undefined ? <button type="button" disabled>{libelle}</button>
          : <button type="button" onClick={() => { setLus(donnees); }}>{libelle}</button>}
      </div>
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {lus !== null && <ModaleParametresCumul parametres={lus} onFermer={() => { setLus(null); }} />}
    </>
  );
}

/**
 * Antibiogramme cumulé (VM-14, EF-18, DV-2.17) : l'URL porte les filtres (EF-04) ; sans période, l'écran propose les douze derniers
 * mois complets et l'inscrit dans l'URL, de sorte que l'adresse affichée rejoue toujours le calcul affiché.
 */
export function PageAntibiogrammeCumule({ peutExporter, peutParametrer }: Proprietes) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const filtres = filtresDesParametres((nom) => parametres.getAll(nom));
  const sansPeriode = estSansPeriode(filtres);
  const cumul = useAntibiogrammeCumule(sansPeriode ? null : filtres);
  if (sansPeriode) {
    return <Navigate replace to={{ search: `?${requeteDesFiltres({ ...filtres, ...periodeParDefaut(new Date()) })}` }} />;
  }
  const calculer = (choisis: FiltresCumul) => { setParametres(requeteDesFiltres(choisis)); };
  return (
    <main>
      <h1>{t("microbiologie.cumul.titre")}</h1>
      <p>{t("microbiologie.cumul.explication")}</p>
      {peutParametrer && <Parametres />}
      <FiltresAntibiogrammeCumule key={parametres.toString()} filtres={filtres} erreur={cumul.error} onCalculer={calculer} />
      {cumul.isPending && <p role="status">{t("commun.chargement")}</p>}
      {cumul.isError && <ErreurCalculCumul erreur={cumul.error} />}
      {cumul.isSuccess && <Resultat cumul={cumul.data} filtres={filtres} peutExporter={peutExporter} />}
    </main>
  );
}
