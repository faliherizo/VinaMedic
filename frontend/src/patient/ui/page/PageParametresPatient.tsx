import { useState } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useParametresPatient } from "../../application/cas-utilisation/useParametresPatient";
import type { ParametresPatient } from "../../domaine/modele/Patient";
import { ModaleParametresPatient } from "../modale/ModaleParametresPatient";

/** Catalogue désigné et ses valeurs, telles que reçues par HL7 (PID-8) ou proposées à la saisie. */
function Designation({ parametres }: { readonly parametres: ParametresPatient }) {
  const { t, i18n } = useTranslation();
  const designe = parametres.catalogues.find((catalogue) => catalogue.id === parametres.catalogueSexesId);
  return (
    <>
      <dl>
        <div>
          <dt>{t("patient.parametres.catalogueSexes")}</dt>
          <dd>{designe === undefined ? t("patient.parametres.aucun")
            : `${designe.code} — ${libelleTraduit(designe.libelles, i18n.language, designe.code)}`}</dd>
        </div>
      </dl>
      {parametres.sexes.length > 0 && (
        <table>
          <caption>{t("patient.parametres.valeurs")}</caption>
          <thead>
            <tr>
              <th scope="col">{t("patient.parametres.colonne.code")}</th>
              <th scope="col">{t("patient.parametres.colonne.libelle")}</th>
              <th scope="col">{t("patient.parametres.colonne.vigueur")}</th>
            </tr>
          </thead>
          <tbody>
            {parametres.sexes.map((sexe) => (
              <tr key={sexe.id}>
                <td>{sexe.code}</td>
                <td>{libelleTraduit(sexe.libelles, i18n.language, sexe.code)}</td>
                <td>{sexe.estEnVigueur ? t("patient.parametres.enVigueur") : t("patient.parametres.retire")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </>
  );
}

/** Paramètres des patients (ST-13 bis, UI-61) : catalogue des sexes désigné par le tenant. */
export function PageParametresPatient() {
  const { t } = useTranslation();
  const parametres = useParametresPatient();
  const [estModification, setEstModification] = useState(false);
  return (
    <main>
      <h1>{t("patient.parametres.titre")}</h1>
      <p>{t("patient.parametres.explication")}</p>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.data !== undefined && (
        <>
          <Designation parametres={parametres.data} />
          <button type="button" onClick={() => setEstModification(true)}>{t("patient.parametres.modifier")}</button>
          {estModification && <ModaleParametresPatient parametres={parametres.data} onFermer={() => setEstModification(false)} />}
        </>
      )}
    </main>
  );
}
