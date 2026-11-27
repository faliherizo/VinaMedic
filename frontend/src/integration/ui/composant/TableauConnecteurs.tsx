import { useTranslation } from "react-i18next";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import type { Connecteur } from "../../domaine/modele/Integration";

interface Proprietes {
  readonly connecteurs: readonly Connecteur[];
  readonly onChangerEtat: (connecteur: Connecteur) => void;
}

/** Connecteurs du tenant ; chaque action nomme le connecteur visé. */
export function TableauConnecteurs({ connecteurs, onChangerEtat }: Proprietes) {
  const { t } = useTranslation();
  const liste = useListePaginee(connecteurs, (connecteur) => `${connecteur.code} ${connecteur.nom}`);
  return (
    <NavigationListe liste={liste} total={connecteurs.length}>
      <table>
      <thead>
        <tr>
          <th scope="col">{t("integration.connecteurs.colonne.connecteur")}</th>
          <th scope="col">{t("integration.connecteurs.colonne.systeme")}</th>
          <th scope="col">{t("integration.connecteurs.colonne.types")}</th>
          <th scope="col">{t("integration.connecteurs.colonne.etat")}</th>
          <th scope="col">{t("integration.connecteurs.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {liste.visibles.map((connecteur) => (
          <tr key={connecteur.id}>
            <td>{`${connecteur.code} — ${connecteur.nom}`}</td>
            <td>{connecteur.systemeSource}</td>
            <td>{[connecteur.typeDossier, connecteur.typeProvincial].filter((type) => type !== null).join(" / ")}</td>
            <td>{t(connecteur.estActif ? "integration.etat.actif" : "integration.etat.desactive")}</td>
            <td>
              <button type="button" onClick={() => onChangerEtat(connecteur)}>
                {t(connecteur.estActif ? "integration.connecteurs.action.desactiver" : "integration.connecteurs.action.reactiver",
                  { code: connecteur.code })}
              </button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
    </NavigationListe>
  );
}
