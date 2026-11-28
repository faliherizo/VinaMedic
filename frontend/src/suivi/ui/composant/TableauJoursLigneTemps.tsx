import { useId } from "react";
import { useTranslation } from "react-i18next";
import { useLibellesLigneTemps, type LibellesLigneTemps } from "../../application/cas-utilisation/useLibellesLigneTemps";
import type { Antibiotique, Culture, Isolat, LigneTemps } from "../../domaine/modele/LigneTemps";
import { dosesDuJour, evenementsDuJour, joursDe, jourDuSejour, mesuresDuJour } from "../../domaine/regle/axe";

/** Région défilante focalisable au clavier (2.1.1) : le tableau ne fait jamais défiler la page. */
const REGION_DEFILANTE_FOCALISABLE = 0;

/** Traduction de react-i18next, valeurs interpolées et pluriels compris. */
type Traduire = ReturnType<typeof useTranslation>["t"];

function bornes(antibiotique: Antibiotique, jour: string, t: Traduire): string {
  const notes = [
    jour === antibiotique.debut ? t(antibiotique.commenceAvant ? "suivi.texte.commenceAvant" : "suivi.texte.debut") : "",
    jour === antibiotique.fin ? t(antibiotique.continueApres ? "suivi.texte.continueApres" : "suivi.texte.fin") : "",
  ].filter((note) => note !== "");
  return notes.length === 0 ? "" : ` (${notes.join(", ")})`;
}

function antibiotiquesDuJour(ligne: LigneTemps, jour: string, libelles: LibellesLigneTemps, t: Traduire): readonly string[] {
  return ligne.antibiotiques.flatMap((antibiotique) => {
    const doses = dosesDuJour(antibiotique, jour);
    if (doses === null) return [];
    const nom = libelles.antibiotique(antibiotique);
    const textes = doses.length === 0 ? [t("suivi.texte.sansDose", { antibiotique: nom })] : doses.map((dose) => t("suivi.texte.doses",
      { count: dose.nombre, antibiotique: nom, quantite: libelles.nombre(dose.quantiteTotale), unite: dose.unite }));
    return textes.map((texte) => `${texte}${bornes(antibiotique, jour, t)}`);
  });
}

function isolat(isolatLu: Isolat, libelles: LibellesLigneTemps, t: Traduire): string {
  const sensibilites = isolatLu.sensibilites.map((ligne) => `${ligne.interpretation} — ${libelles.valeur(ligne.antimicrobien,
    t("suivi.antibiotiqueRetire"))}`).join(" ; ");
  return t("suivi.texte.isolat", { organisme: libelles.valeur(isolatLu.organisme, t("suivi.organismeInconnu")), sensibilites });
}

function culturesDuJour(cultures: readonly Culture[], jour: string, libelles: LibellesLigneTemps, t: Traduire): readonly string[] {
  return cultures.flatMap((culture) => {
    const specimen = libelles.valeur(culture.specimen, t("suivi.specimenInconnu"));
    const courante = culture.versions.at(-1);
    return evenementsDuJour(culture, jour).flatMap((evenement) => {
      if (evenement.nature === "PRELEVEMENT") return [t("suivi.texte.prelevement", { specimen })];
      const version = culture.versions.find((lue) => lue.numero === evenement.numero);
      const organismes = (version?.organismes ?? []).map((organisme) => libelles.valeur(organisme, t("suivi.organismeInconnu")));
      const texte = t("suivi.texte.version", { specimen, statut: t(`suivi.statut.${evenement.nature}`),
        organismes: organismes.length === 0 ? t("suivi.aucunOrganisme") : organismes.join(", ") });
      const isolats = courante?.numero === evenement.numero ? culture.isolats.map((lu) => isolat(lu, libelles, t)) : [];
      return [texte, ...isolats];
    });
  });
}

function Cellule({ textes }: { readonly textes: readonly string[] }) {
  const { t } = useTranslation();
  if (textes.length === 0) return <td>{t("suivi.rien")}</td>;
  return <td><ul className="liste-jour">{textes.map((texte, rang) => <li key={`${String(rang)}-${texte}`}>{texte}</li>)}</ul></td>;
}

/**
 * Alternative textuelle complète du graphique (1.1.1, 1.3.1) : un jour par ligne, une famille par colonne, chaque élément écrit
 * en toutes lettres (doses, statut de la culture, valeur et unité de chaque mesure).
 */
export function TableauJoursLigneTemps({ ligne }: { readonly ligne: LigneTemps }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesLigneTemps(t, i18n.language);
  const titre = useId();
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="ligne-temps-jours">
        <caption id={titre}>{t("suivi.tableau", { du: libelles.jourLong(ligne.du), au: libelles.jourLong(ligne.au) })}</caption>
        <thead>
          <tr>
            <th scope="col">{t("suivi.colonnes.jour")}</th>
            <th scope="col">{t("suivi.colonnes.sejour")}</th>
            <th scope="col">{t("suivi.colonnes.antibiotiques")}</th>
            <th scope="col">{t("suivi.colonnes.cultures")}</th>
            <th scope="col">{t("suivi.colonnes.analyses")}</th>
          </tr>
        </thead>
        <tbody>
          {joursDe(ligne).map((jour) => (
            <tr key={jour}>
              <th scope="row">{libelles.jourLong(jour)}</th>
              <Cellule textes={ligne.sejours.map((sejour) => jourDuSejour(sejour, jour)).flatMap((etat) => etat === null ? []
                : [t(`suivi.texte.${etat}`)])} />
              <Cellule textes={antibiotiquesDuJour(ligne, jour, libelles, t)} />
              <Cellule textes={culturesDuJour(ligne.cultures, jour, libelles, t)} />
              <Cellule textes={ligne.analyses.flatMap((serie) => mesuresDuJour(serie.mesures, jour).map((mesure) => t("suivi.texte.mesure", {
                analyse: libelles.valeur(serie.analyse, t("suivi.analyseRetiree")), valeur: libelles.mesure(mesure),
                statut: t(`suivi.statut.${mesure.statut}`) })))} />
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
