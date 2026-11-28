import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRejouerMessage } from "../../application/cas-utilisation/useCommandesIntegration";
import type { MessageEnException, ResultatRejeu } from "../../domaine/modele/Integration";

interface Proprietes {
  readonly message: MessageEnException;
  readonly onRejoue: (resultat: ResultatRejeu) => void;
  readonly onFermer: () => void;
}

/**
 * Confirmation du rejeu (VM-04, CA-5) : le message est retraité tel que reçu, avec la configuration corrigée. Un refus (message
 * déjà traité, contenu non conservé, connecteur désactivé) est expliqué par l'alerte commune, modale ouverte.
 */
export function ModaleRejeuMessage({ message, onRejoue, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const rejeu = useRejouerMessage();
  const confirmer = () => { rejeu.mutate(message.id, { onSuccess: onRejoue }); };
  return (
    <ModaleDialogue titre={t("integration.rejeu.titre", { controle: message.controle })} onFermer={onFermer}>
      <p>{t("integration.rejeu.explication")}</p>
      {rejeu.isError && <AlerteErreur erreur={rejeu.error} />}
      <div className="actions">
        <button type="button" className="principal" disabled={rejeu.isPending} onClick={confirmer}>
          {t("integration.rejeu.confirmer")}
        </button>
        <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
      </div>
    </ModaleDialogue>
  );
}
