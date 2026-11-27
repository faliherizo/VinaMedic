import { useTranslation } from "react-i18next";
import type { Connecteur, MessageEnException } from "../../domaine/modele/Integration";

interface Proprietes {
  readonly messages: readonly MessageEnException[];
  readonly connecteurs: readonly Connecteur[];
}

/** Messages en exception (UI-23) : en-tête et motif traduit ; la source les renvoie une fois la configuration corrigée. */
export function TableauExceptions({ messages, connecteurs }: Proprietes) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "short" });
  const codeDe = (id: string) => connecteurs.find((connecteur) => connecteur.id === id)?.code ?? "—";
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("integration.exceptions.colonne.recuLe")}</th>
          <th scope="col">{t("integration.exceptions.colonne.connecteur")}</th>
          <th scope="col">{t("integration.exceptions.colonne.message")}</th>
          <th scope="col">{t("integration.exceptions.colonne.motif")}</th>
        </tr>
      </thead>
      <tbody>
        {messages.map((message) => (
          <tr key={message.id}>
            <td>{date.format(new Date(message.recuLe))}</td>
            <td>{codeDe(message.connecteurId)}</td>
            <td>{`${message.evenement} · ${message.controle}`}</td>
            <td>{t(`commun.erreur.${message.motif}`)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
