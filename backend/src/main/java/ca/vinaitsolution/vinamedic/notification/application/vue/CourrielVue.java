package ca.vinaitsolution.vinamedic.notification.application.vue;

/** Courriel prêt à l'envoi : destinataire, sujet et corps génériques (aucun renseignement de santé). */
public record CourrielVue(String destinataire, String sujet, String corps) {
}
