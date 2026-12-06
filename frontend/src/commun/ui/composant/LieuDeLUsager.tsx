import { useTranslation } from "react-i18next";
import type { LieuUsager } from "../../domaine/modele/LieuUsager";

/**
 * Lieu de l'usager écrit en toutes lettres (VM-27, maquettes 09 et 11) : « Unité (CODE) », « Unité non précisée (CODE) », ou
 * « Lieu non disponible » — sans séjour en cours ou hors de la portée de l'utilisateur, rien ne distingue les deux cas.
 */
export function LieuDeLUsager({ lieu }: { readonly lieu: LieuUsager | null }) {
  const { t } = useTranslation();
  if (lieu === null) return <>{t("commun.lieuUsager.inconnu")}</>;
  if (lieu.uniteNom === null) return <>{t("commun.lieuUsager.sansUnite", { installation: lieu.installationCode })}</>;
  return <>{t("commun.lieuUsager.unite", { unite: lieu.uniteNom, installation: lieu.installationCode })}</>;
}
