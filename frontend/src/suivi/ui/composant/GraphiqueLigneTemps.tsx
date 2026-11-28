import { useId } from "react";
import { useTranslation } from "react-i18next";
import { useLibellesLigneTemps } from "../../application/cas-utilisation/useLibellesLigneTemps";
import type { Analyse, Antibiotique, Culture, LigneTemps, SejourLigneTemps } from "../../domaine/modele/LigneTemps";
import { dosesDuJour, evenementsDuJour, joursDe, jourDuSejour, mesuresDuJour } from "../../domaine/regle/axe";

/**
 * Une région qui défile doit recevoir le focus pour que le clavier la fasse défiler (2.1.1, règle axe « scrollable-region-focusable ») :
 * c'est le seul élément non interactif focalisable du graphique, nommé par sa légende.
 */
const REGION_DEFILANTE_FOCALISABLE = 0;

interface Ligne {
  readonly jours: readonly string[];
}

function LigneSejour({ sejour, jours }: Ligne & { readonly sejour: SejourLigneTemps }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesLigneTemps(t, i18n.language);
  return (
    <tr>
      <th scope="row">{t("suivi.sejour", { jour: libelles.jourCourt(sejour.jourAdmission) })}</th>
      {jours.map((jour) => {
        const etat = jourDuSejour(sejour, jour);
        return <td key={jour} className={etat === null ? undefined : "jour-actif jour-sejour"}>
          {etat === null ? "" : t(`suivi.marqueur.${etat}`)}</td>;
      })}
    </tr>
  );
}

/** Bande d'un antibiotique : chaque jour de la période porte son nombre de doses (0 un jour toléré sans dose). */
function LigneAntibiotique({ antibiotique, jours }: Ligne & { readonly antibiotique: Antibiotique }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesLigneTemps(t, i18n.language);
  return (
    <tr>
      <th scope="row" title={libelles.antibiotique(antibiotique)}>{libelles.antibiotiqueAbrege(antibiotique)}</th>
      {jours.map((jour) => {
        const doses = dosesDuJour(antibiotique, jour);
        return <td key={jour} className={doses === null ? undefined : "jour-actif jour-antibiotique"}>
          {doses === null ? "" : libelles.nombre(doses.reduce((total, dose) => total + dose.nombre, 0))}</td>;
      })}
    </tr>
  );
}

/** Marqueurs d'une culture : prélèvement, puis chaque version reçue, en lettres (jamais la seule couleur). */
function LigneCulture({ culture, jours }: Ligne & { readonly culture: Culture }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesLigneTemps(t, i18n.language);
  return (
    <tr>
      <th scope="row">{t("suivi.culture", { specimen: libelles.valeur(culture.specimen, t("suivi.specimenInconnu")) })}</th>
      {jours.map((jour) => {
        const evenements = evenementsDuJour(culture, jour);
        return <td key={jour} className={evenements.length === 0 ? undefined : "jour-actif jour-culture"}>
          {evenements.map((evenement) => t(`suivi.marqueur.${evenement.nature}`)).join(" · ")}</td>;
      })}
    </tr>
  );
}

function LigneAnalyse({ serie, jours }: Ligne & { readonly serie: Analyse }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesLigneTemps(t, i18n.language);
  return (
    <tr>
      <th scope="row">{libelles.valeur(serie.analyse, t("suivi.analyseRetiree"))}</th>
      {jours.map((jour) => <td key={jour}>{mesuresDuJour(serie.mesures, jour).map((mesure) => mesure.valeur).join(" / ")}</td>)}
    </tr>
  );
}

/**
 * Graphique de type Gantt (DV-2.11) : un jour par colonne, une ligne par séjour, antibiotique, culture et analyse suivie. C'est un
 * tableau : chaque case dit en texte ce que sa couleur montre ; il défile dans sa région, jamais la page.
 */
export function GraphiqueLigneTemps({ ligne }: { readonly ligne: LigneTemps }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesLigneTemps(t, i18n.language);
  const titre = useId();
  const jours = joursDe(ligne);
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="ligne-temps-gantt">
        <caption id={titre}>{t("suivi.graphique", { du: libelles.jourLong(ligne.du), au: libelles.jourLong(ligne.au) })}</caption>
        <thead>
          <tr>
            <th scope="col">{t("suivi.serie")}</th>
            {jours.map((jour) => <th key={jour} scope="col" title={libelles.jourLong(jour)}>{libelles.jourCourt(jour)}</th>)}
          </tr>
        </thead>
        <tbody>
          {ligne.sejours.map((sejour) => <LigneSejour key={sejour.id} sejour={sejour} jours={jours} />)}
          {ligne.antibiotiques.map((antibiotique) => <LigneAntibiotique key={`${antibiotique.antimicrobien.code ?? ""}-${antibiotique.voie}-${antibiotique.debut}`}
            antibiotique={antibiotique} jours={jours} />)}
          {ligne.cultures.map((culture) => <LigneCulture key={culture.resultatId} culture={culture} jours={jours} />)}
          {ligne.analyses.map((serie) => <LigneAnalyse key={serie.analyse.id ?? serie.analyse.code ?? ""} serie={serie} jours={jours} />)}
        </tbody>
      </table>
    </div>
  );
}
