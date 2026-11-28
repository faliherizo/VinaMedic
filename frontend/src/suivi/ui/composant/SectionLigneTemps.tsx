import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useLibellesLigneTemps } from "../../application/cas-utilisation/useLibellesLigneTemps";
import { useLigneTemps } from "../../application/cas-utilisation/useLigneTemps";
import type { Fenetre, LigneTemps } from "../../domaine/modele/LigneTemps";
import { estVide, fenetreVoisine } from "../../domaine/regle/axe";
import { GraphiqueLigneTemps } from "./GraphiqueLigneTemps";
import { TableauJoursLigneTemps } from "./TableauJoursLigneTemps";

function NavigationFenetre({ ligne, onChanger }: { readonly ligne: LigneTemps; readonly onChanger: (fenetre: Fenetre) => void }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesLigneTemps(t, i18n.language);
  return (
    <nav className="navigation-fenetre" aria-label={t("suivi.navigation")}>
      <button type="button" onClick={() => { onChanger(fenetreVoisine(ligne, -1)); }}>{t("suivi.precedente")}</button>
      <p aria-live="polite">{t("suivi.fenetre", { du: libelles.jourLong(ligne.du), au: libelles.jourLong(ligne.au) })}</p>
      <button type="button" onClick={() => { onChanger(fenetreVoisine(ligne, 1)); }}>{t("suivi.suivante")}</button>
    </nav>
  );
}

function Contenu({ ligne, onChanger }: { readonly ligne: LigneTemps; readonly onChanger: (fenetre: Fenetre) => void }) {
  const { t } = useTranslation();
  return (
    <>
      <NavigationFenetre ligne={ligne} onChanger={onChanger} />
      {estVide(ligne) ? <p>{t("suivi.aucune")}</p> : (
        <>
          <p className="legende-ligne-temps">{t("suivi.legende")}</p>
          <GraphiqueLigneTemps ligne={ligne} />
          <TableauJoursLigneTemps ligne={ligne} />
        </>
      )}
    </>
  );
}

/**
 * Ligne du temps de l'usager (VM-08, EF-12) : séjours, antibiotiques, cultures et analyses suivies sur un même axe de jours,
 * graphique doublé de son tableau jour par jour ; chaque ouverture est consignée par le serveur (EF-34).
 */
export function SectionLigneTemps() {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  const [fenetre, setFenetre] = useState<Fenetre | null>(null);
  const ligneTemps = useLigneTemps(id, fenetre);
  return (
    <section aria-labelledby="titre-ligne-temps">
      <h3 id="titre-ligne-temps">{t("suivi.titre")}</h3>
      {ligneTemps.isPending && <p role="status">{t("commun.chargement")}</p>}
      {ligneTemps.isError && <AlerteErreur erreur={ligneTemps.error} />}
      {ligneTemps.data !== undefined && <Contenu ligne={ligneTemps.data} onChanger={setFenetre} />}
    </section>
  );
}
