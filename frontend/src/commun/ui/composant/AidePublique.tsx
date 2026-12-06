import { useTranslation } from "react-i18next";

/** Écrans publics dotés d'une aide (EF-01) : la clé désigne la ressource `aide.<cle>` (titre, objet, étapes, notions). */
export type CleAidePublique = "connexion" | "motDePasseOublie" | "reinitialisationMotDePasse";

/** Liste traduite (étapes, notions) : ses textes, ou aucun si la ressource n'est pas une liste. */
function textesDeListe(valeur: unknown): readonly string[] {
  return Array.isArray(valeur) ? valeur.filter((element): element is string => typeof element === "string") : [];
}

/**
 * Aide d'un écran public (VM-22, EF-01 « aide en ligne par écran ») : avant la connexion, sans les consignes de l'organisation, qui
 * exigent une session. Divulgation native repliée (`<details>`, clavier et lecteurs d'écran sans script), placée en fin de page sur
 * chaque écran public pour être trouvée au même endroit (WCAG 3.2.6).
 */
export function AidePublique({ cle }: { readonly cle: CleAidePublique }) {
  const { t } = useTranslation();
  const liste = (rubrique: "etapes" | "notions") => textesDeListe(t(`aide.${cle}.${rubrique}`, { returnObjects: true }));
  return (
    <details className="aide-publique">
      <summary>{t("aide.ui.titreModale", { titre: t(`aide.${cle}.titre`) })}</summary>
      <h2>{t("aide.ui.objet")}</h2>
      <p>{t(`aide.${cle}.objet`)}</p>
      <h2>{t("aide.ui.etapes")}</h2>
      <ol>{liste("etapes").map((etape) => <li key={etape}>{etape}</li>)}</ol>
      <h2>{t("aide.ui.notions")}</h2>
      <ul>{liste("notions").map((notion) => <li key={notion}>{notion}</li>)}</ul>
    </details>
  );
}
