import { useState } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useModelesRapport, useTypesRapport } from "../../application/cas-utilisation/useRapports";
import type { ModeleRapport } from "../../domaine/modele/Rapport";
import { estGlissante } from "../../domaine/regle/modeles";
import { ModaleModeleRapport } from "../modale/ModaleModeleRapport";

function Periode({ modele }: { readonly modele: ModeleRapport }) {
  const { t } = useTranslation();
  const periode = modele.periode;
  return <>{estGlissante(periode) ? t("rapport.modeles.glissante", { count: periode.joursGlissants })
    : t("rapport.modeles.fixe", { du: periode.du, au: periode.au })}</>;
}

function TableauModeles({ modeles, onModifier }: { readonly modeles: readonly ModeleRapport[];
  readonly onModifier: (modele: ModeleRapport) => void }) {
  const { t, i18n } = useTranslation();
  return (
    <table>
      <caption>{t("rapport.modeles.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("rapport.modeles.colonnes.code")}</th><th scope="col">{t("rapport.modeles.colonnes.libelle")}</th>
          <th scope="col">{t("rapport.modeles.colonnes.type")}</th><th scope="col">{t("rapport.modeles.colonnes.periode")}</th>
          <th scope="col">{t("rapport.modeles.colonnes.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {modeles.map((modele) => (
          <tr key={modele.id}>
            <td>{modele.code}</td>
            <td>{libelleTraduit(modele.libelles, i18n.language, modele.code)}</td>
            <td>{t(`rapport.type.${modele.type}`)}</td>
            <td><Periode modele={modele} /></td>
            <td><button type="button" onClick={() => onModifier(modele)}>{t("rapport.modeles.modifier", { code: modele.code })}</button></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Rapports préconfigurés du tenant (VM-15, EF-05), administrés par un superutilisateur : liste par code, création et modification. */
export function PageModelesRapport() {
  const { t } = useTranslation();
  const modeles = useModelesRapport();
  const types = useTypesRapport();
  const [ouvert, setOuvert] = useState<{ readonly modele: ModeleRapport | null } | null>(null);
  return (
    <main>
      <h1>{t("rapport.modeles.titre")}</h1>
      <p>{t("rapport.modeles.explication")}</p>
      <div className="actions">
        <button type="button" disabled={!types.isSuccess} onClick={() => setOuvert({ modele: null })}>{t("rapport.modeles.nouveau")}</button>
      </div>
      <p role="status">{modeles.isPending ? t("commun.chargement") : t("rapport.modeles.nombre", { count: modeles.data?.length ?? 0 })}</p>
      {modeles.isError && <AlerteErreur erreur={modeles.error} />}
      {modeles.isSuccess && modeles.data.length > 0 && <TableauModeles modeles={modeles.data} onModifier={(modele) => setOuvert({ modele })} />}
      {ouvert !== null && types.isSuccess && <ModaleModeleRapport modele={ouvert.modele} types={types.data} onFermer={() => setOuvert(null)} />}
    </main>
  );
}
