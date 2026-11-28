import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { FenetreAntibiotiques, MoleculeFenetre } from "../../domaine/modele/AntibiotiquesInfection";
import { formaterCentieme, formaterEntier, formaterJour, libelleMolecule } from "../../domaine/regle/formatage";
import { ValeurAbsente } from "./ValeurAbsente";

/** Région défilante focalisable (2.1.1), nommée par la légende du tableau : la page ne défile jamais à 390 px. */
const REGION_DEFILANTE_FOCALISABLE = 0;

const COLONNES = ["molecule", "jours", "administrations", "ddd", "administrationsSansDdd", "premierJour", "dernierJour", "voies"] as const;

function LigneMolecule({ ligne }: { readonly ligne: MoleculeFenetre }) {
  const { i18n } = useTranslation();
  const langue = i18n.language;
  return (
    <tr>
      <th scope="row">{libelleMolecule(ligne.molecule, langue)}</th>
      <td className="nombre">{formaterEntier(ligne.jours, langue)}</td>
      <td className="nombre">{formaterEntier(ligne.administrations, langue)}</td>
      <td className="nombre">{ligne.ddd === null ? <ValeurAbsente explication="consommation.infection.dddAbsente" /> : formaterCentieme(ligne.ddd, langue)}</td>
      <td className="nombre">{formaterEntier(ligne.administrationsSansDdd, langue)}</td>
      <td>{formaterJour(ligne.premierJour, langue)}</td>
      <td>{formaterJour(ligne.dernierJour, langue)}</td>
      <td>{ligne.voies.join(", ")}</td>
    </tr>
  );
}

interface Proprietes {
  /** « Avant l'infection » ou « Pendant le traitement », déjà traduit. */
  readonly titre: string;
  readonly fenetre: FenetreAntibiotiques;
}

/** Une fenêtre : sa période, son LOT en légende, puis les molécules reçues (jours, administrations, DDD, premier et dernier jour, voies). */
export function TableauFenetre({ titre, fenetre }: Proprietes) {
  const { t, i18n } = useTranslation();
  const legende = useId();
  const periode = t("consommation.infection.periode", { du: formaterJour(fenetre.du, i18n.language), au: formaterJour(fenetre.au, i18n.language) });
  return (
    <article aria-labelledby={`${legende}-titre`} className="fenetre-infection">
      <h4 id={`${legende}-titre`}>{t("consommation.infection.titreFenetre", { fenetre: titre, periode })}</h4>
      {fenetre.molecules.length === 0 ? <p>{t("consommation.infection.aucune")}</p> : (
        <div className="defilement-horizontal" role="region" aria-labelledby={legende} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
          <table className="tableau-consommation">
            <caption id={legende}>{t("consommation.infection.legende", { fenetre: titre, periode, count: fenetre.lot })}</caption>
            <thead>
              <tr>{COLONNES.map((colonne) => <th key={colonne} scope="col">{t(`consommation.infection.colonne.${colonne}`)}</th>)}</tr>
            </thead>
            <tbody>
              {fenetre.molecules.map((ligne) => <LigneMolecule key={ligne.molecule.code} ligne={ligne} />)}
            </tbody>
          </table>
        </div>
      )}
    </article>
  );
}
