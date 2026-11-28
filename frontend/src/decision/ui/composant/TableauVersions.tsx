import { useTranslation } from "react-i18next";
import type { RegleDepistage, VersionRegle } from "../../domaine/modele/Decision";
import { resumeParametres } from "../../domaine/regle/parametres";

export type ActionVersion = "approbation" | "refus";

interface Proprietes {
  readonly regle: RegleDepistage;
  readonly peutApprouver: boolean;
  readonly onAction: (version: VersionRegle, action: ActionVersion) => void;
}

/** Statut écrit (jamais la seule couleur) et version en vigueur signalée en texte. */
function Statut({ version }: { readonly version: VersionRegle }) {
  const { t } = useTranslation();
  return (
    <>
      {t(`decision.statut.${version.statut}`)}
      {version.estEnVigueur && <><br /><strong>{t("decision.regles.enVigueur")}</strong></>}
      {version.motifRefus !== null && <><br />{t("decision.regles.motifRefus", { motif: version.motifRefus })}</>}
    </>
  );
}

/** Une version : contenu, statut, personnes nommées (jamais leur identifiant), actions sur un brouillon. */
function LigneVersion({ regle, version, peutApprouver, onAction }: Proprietes & { readonly version: VersionRegle }) {
  const { t } = useTranslation();
  const nom = (personne: string | null) => personne ?? t("decision.regles.autrePersonne");
  const estBrouillon = version.statut === "BROUILLON";
  return (
    <tr>
      <td>{version.numero}</td>
      <td>{t(`decision.strategie.${version.strategie}`)}</td>
      <td>{resumeParametres(version.parametres)}</td>
      <td>{version.priorite}</td>
      <td>{version.effetDu}</td>
      <td><Statut version={version} /></td>
      <td>{nom(version.redigePar)}</td>
      <td>{estBrouillon ? "" : nom(version.decidePar)}</td>
      <td>
        {peutApprouver && estBrouillon && (
          <div className="actions">
            <button type="button" onClick={() => onAction(version, "approbation")}>
              {t("decision.regles.approuver", { numero: version.numero, code: regle.code })}</button>
            <button type="button" onClick={() => onAction(version, "refus")}>
              {t("decision.regles.refuser", { numero: version.numero, code: regle.code })}</button>
          </div>
        )}
      </td>
    </tr>
  );
}

/** Versions d'une règle (EF-19 : historique des seuils), par numéro ; un brouillon s'approuve ou se refuse ici. */
export function TableauVersions({ regle, peutApprouver, onAction }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{t("decision.regles.versions", { code: regle.code })}</caption>
      <thead>
        <tr>
          <th scope="col">{t("decision.regles.numero")}</th><th scope="col">{t("decision.regles.strategie")}</th>
          <th scope="col">{t("decision.regles.parametres")}</th><th scope="col">{t("decision.regles.priorite")}</th>
          <th scope="col">{t("decision.regles.effetDu")}</th><th scope="col">{t("decision.regles.statut")}</th>
          <th scope="col">{t("decision.regles.redaction")}</th><th scope="col">{t("decision.regles.decision")}</th>
          <th scope="col">{t("decision.regles.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {regle.versions.map((version) => (
          <LigneVersion key={version.numero} regle={regle} version={version} peutApprouver={peutApprouver} onAction={onAction} />
        ))}
      </tbody>
    </table>
  );
}
