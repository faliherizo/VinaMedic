import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { AxeRegroupement, Consommation, IndicateursConsommation, LieuConsommation, LigneConsommation } from "../../domaine/modele/Consommation";
import { formaterCentieme, formaterEntier, formaterJour, libelleLieu, libelleMolecule } from "../../domaine/regle/formatage";
import { ValeurAbsente } from "./ValeurAbsente";

/**
 * Une région qui défile doit recevoir le focus pour que le clavier la fasse défiler (2.1.1, règle axe « scrollable-region-focusable ») :
 * le tableau défile dans sa région nommée par sa légende, jamais la page.
 */
const REGION_DEFILANTE_FOCALISABLE = 0;

/** Colonnes numériques, dans l'ordre : dénominateur, puis chaque numérateur suivi de son indicateur pour 1 000 jours-présence. */
const COLONNES = ["joursPresence", "ddd", "dddPour1000", "dot", "dotPour1000", "lot", "lotPour1000", "administrations",
  "administrationsSansDdd"] as const;

function Taux({ valeur }: { readonly valeur: number | null }) {
  const { i18n } = useTranslation();
  return <td className="nombre">{valeur === null ? <ValeurAbsente explication="consommation.indicateurAbsent" /> : formaterCentieme(valeur, i18n.language)}</td>;
}

function CellulesIndicateurs({ joursPresence, indicateurs }: { readonly joursPresence: number; readonly indicateurs: IndicateursConsommation }) {
  const { i18n } = useTranslation();
  const entier = (valeur: number) => <td className="nombre">{formaterEntier(valeur, i18n.language)}</td>;
  return (
    <>
      {entier(joursPresence)}
      <td className="nombre">{formaterCentieme(indicateurs.ddd, i18n.language)}</td>
      <Taux valeur={indicateurs.dddPour1000} />
      {entier(indicateurs.dot)}
      <Taux valeur={indicateurs.dotPour1000} />
      {entier(indicateurs.lot)}
      <Taux valeur={indicateurs.lotPour1000} />
      {entier(indicateurs.administrations)}
      {entier(indicateurs.administrationsSansDdd)}
    </>
  );
}

/** Texte de la dimension d'une ligne ; un lieu retiré de l'organisation est annoncé, une dimension non rendue aussi. */
function useTexteDimension(): (axe: AxeRegroupement, ligne: LigneConsommation) => string {
  const { t, i18n } = useTranslation();
  const lieu = (valeur: LieuConsommation | null) => (valeur === null ? null : libelleLieu(valeur) ?? t("consommation.lieuRetire"));
  return (axe, ligne) => {
    const textes: Readonly<Record<AxeRegroupement, string | null>> = {
      INSTALLATION: lieu(ligne.installation), UNITE: lieu(ligne.unite), CLASSE_ATC: ligne.classeAtc, VOIE: ligne.voie,
      MOLECULE: ligne.molecule === null ? null : libelleMolecule(ligne.molecule, i18n.language),
      MEDECIN: ligne.medecin === null ? null : ligne.medecin.nom === null ? ligne.medecin.identifiant
        : t("consommation.medecinNomme", { nom: ligne.medecin.nom, identifiant: ligne.medecin.identifiant }),
    };
    return textes[axe] ?? t("consommation.nonPrecise");
  };
}

function Ligne({ axes, ligne }: { readonly axes: readonly AxeRegroupement[]; readonly ligne: LigneConsommation }) {
  const texte = useTexteDimension();
  return (
    <tr>
      {axes.map((axe, rang) => (rang === 0 ? <th key={axe} scope="row">{texte(axe, ligne)}</th> : <td key={axe}>{texte(axe, ligne)}</td>))}
      <CellulesIndicateurs joursPresence={ligne.joursPresence} indicateurs={ligne.indicateurs} />
    </tr>
  );
}

function cleDeLigne(axes: readonly AxeRegroupement[], ligne: LigneConsommation): string {
  return JSON.stringify([axes, ligne.installation?.id, ligne.unite?.id, ligne.molecule?.code, ligne.classeAtc, ligne.voie, ligne.medecin?.identifiant]);
}

/** Lignes ventilées puis total de la population en pied de tableau ; sans ventilation, seul le total figure. */
export function TableauConsommation({ consommation }: { readonly consommation: Consommation }) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  const axes = consommation.regrouperPar;
  const ventilation = axes.length === 0 ? t("consommation.sansVentilation")
    : t("consommation.ventilation", { axes: axes.map((axe) => t(`consommation.axe.${axe}`)).join(", ") });
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="tableau-consommation">
        <caption id={titre}>{t("consommation.tableau", { du: formaterJour(consommation.du, i18n.language),
          au: formaterJour(consommation.au, i18n.language), ventilation })}</caption>
        <thead>
          <tr>
            {axes.length === 0 ? <th scope="col">{t("consommation.colonne.population")}</th>
              : axes.map((axe) => <th key={axe} scope="col">{t(`consommation.axe.${axe}`)}</th>)}
            {COLONNES.map((colonne) => <th key={colonne} scope="col" className="nombre">{t(`consommation.colonne.${colonne}`)}</th>)}
          </tr>
        </thead>
        <tbody>
          {axes.length > 0 && consommation.lignes.elements.map((ligne) => <Ligne key={cleDeLigne(axes, ligne)} axes={axes} ligne={ligne} />)}
        </tbody>
        <tfoot>
          <tr>
            <th scope="row" colSpan={Math.max(axes.length, 1)}>{t("consommation.total")}</th>
            <CellulesIndicateurs joursPresence={consommation.joursPresence} indicateurs={consommation.total} />
          </tr>
        </tfoot>
      </table>
    </div>
  );
}
