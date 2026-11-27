import { useState } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useParametresLaboratoire } from "../../application/cas-utilisation/useParametresLaboratoire";
import type { ParametresLaboratoire } from "../../domaine/modele/Laboratoire";
import { ModaleParametresLaboratoire } from "../modale/ModaleParametresLaboratoire";

/** Désignations en vigueur ; un catalogue non désigné est dit « aucun » (les résultats seront alors mis en exception). */
function Designations({ parametres }: { readonly parametres: ParametresLaboratoire }) {
  const { t, i18n } = useTranslation();
  const nom = (id: string | null) => {
    const catalogue = parametres.catalogues.find((candidat) => candidat.id === id);
    if (catalogue === undefined) return t("laboratoire.aucun");
    return `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`;
  };
  const codes = parametres.codesObservationOrganisme;
  return (
    <dl>
      <dt>{t("laboratoire.champ.specimens")}</dt>
      <dd>{nom(parametres.catalogueSpecimensId)}</dd>
      <dt>{t("laboratoire.champ.organismes")}</dt>
      <dd>{nom(parametres.catalogueOrganismesId)}</dd>
      <dt>{t("laboratoire.champ.codes")}</dt>
      <dd>{codes.length === 0 ? t("laboratoire.aucun") : codes.join(", ")}</dd>
    </dl>
  );
}

/** Paramètres du laboratoire (ST-01 bis, UI-35) : catalogues désignés et codes d'observation d'organisme du tenant. */
export function PageLaboratoire() {
  const { t } = useTranslation();
  const parametres = useParametresLaboratoire();
  const [estModification, setEstModification] = useState(false);
  return (
    <main>
      <h1>{t("laboratoire.titre")}</h1>
      <section aria-labelledby="titre-parametres-laboratoire">
        <h2 id="titre-parametres-laboratoire">{t("laboratoire.parametres.titre")}</h2>
        <p>{t("laboratoire.parametres.explication")}</p>
        {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
        {parametres.isError && <AlerteErreur erreur={parametres.error} />}
        {parametres.data !== undefined && (
          <>
            <Designations parametres={parametres.data} />
            <button type="button" onClick={() => setEstModification(true)}>{t("laboratoire.parametres.modifier")}</button>
            {estModification && <ModaleParametresLaboratoire parametres={parametres.data} onFermer={() => setEstModification(false)} />}
          </>
        )}
      </section>
    </main>
  );
}
