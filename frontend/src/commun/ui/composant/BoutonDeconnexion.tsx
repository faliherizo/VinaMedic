import { useQueryClient } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { useSession } from "../../application/cas-utilisation/useSession";

/** Ferme la session de l'onglet et oublie les données en cache ; la garde renvoie alors à la connexion (MT-02 ter, règle 5). */
export function BoutonDeconnexion() {
  const { t } = useTranslation();
  const session = useSession();
  const requetes = useQueryClient();
  const deconnecter = () => {
    requetes.removeQueries();
    session.fermer("deconnexion");
  };
  return <button type="button" className="deconnexion" onClick={deconnecter}>{t("application.deconnexion")}</button>;
}
