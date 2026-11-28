import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { Sensibilite } from "../../domaine/modele/Antibiogramme";
import { lignesAntibiotiques, type Culture, type IsolatCourant } from "../../domaine/regle/culture";
import { useLibellesAntibiogramme } from "../../application/cas-utilisation/useLibellesAntibiogramme";

/**
 * Une région qui défile doit recevoir le focus pour que le clavier la fasse défiler (2.1.1, règle axe « scrollable-region-focusable ») :
 * c'est le seul élément non interactif focalisable de la section, nommé par la légende du tableau.
 */
const REGION_DEFILANTE_FOCALISABLE = 0;

function EnteteIsolat({ isolat }: { readonly isolat: IsolatCourant }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesAntibiogramme(t, i18n.language);
  const { courante, antibiogramme } = isolat;
  return (
    <th scope="col">
      <span className="ligne-entete">{libelles.organisme(courante.organisme)}</span>
      <span className="ligne-entete">{t("microbiologie.isolat", { numero: antibiogramme.numeroIsolat })}</span>
      <span className="ligne-entete detail-entete">
        {`${t(`microbiologie.statut.${courante.statut}`)} · ${t("microbiologie.version", { numero: courante.numero,
          total: antibiogramme.versions.length })}`}
      </span>
    </th>
  );
}

/** Interprétation doublée de son texte (jamais la seule couleur), puis valeur, unité et méthode transmises. */
export function CelluleSensibilite({ sensibilite }: { readonly sensibilite: Sensibilite | null }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesAntibiogramme(t, i18n.language);
  if (sensibilite === null) return <td>{t("microbiologie.nonTeste")}</td>;
  const detail = libelles.detail(sensibilite);
  return (
    <td>
      <span className={`interpretation interpretation-${sensibilite.interpretation}`}>{libelles.interpretation(sensibilite)}</span>
      {detail !== "" && <span className="detail-mesure">{detail}</span>}
    </td>
  );
}

/** Antibiotique × isolat sur la version courante de chaque isolat ; le tableau défile dans sa région, jamais la page. */
export function TableauAntibiogramme({ culture }: { readonly culture: Culture }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesAntibiogramme(t, i18n.language);
  const titre = useId();
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="tableau-antibiogramme">
        <caption id={titre}>{t("microbiologie.tableau", { culture: culture.identifiantSource })}</caption>
        <thead>
          <tr>
            <th scope="col">{t("microbiologie.antibiotique")}</th>
            {culture.isolats.map((isolat) => <EnteteIsolat key={isolat.antibiogramme.id} isolat={isolat} />)}
          </tr>
        </thead>
        <tbody>
          {lignesAntibiotiques(culture).map((ligne) => (
            <tr key={ligne.antimicrobien.code}>
              <th scope="row">
                <abbr title={libelles.antibiotique(ligne.antimicrobien)}>{libelles.abreviation(ligne.antimicrobien)}</abbr>
                <span className="libelle-complet">{libelles.antibiotique(ligne.antimicrobien)}</span>
              </th>
              {ligne.cellules.map((cellule) => <CelluleSensibilite key={cellule.antibiogramme} sensibilite={cellule.sensibilite} />)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
