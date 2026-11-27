package ca.vinaitsolution.vinamedic.locataire.application.vue;

import ca.vinaitsolution.vinamedic.commun.application.vue.FournisseurIdentiteVue;

/** Fournisseur d'un tenant tel que la console de l'éditeur l'affiche, actif ou non. */
public record ReglageFournisseurVue(FournisseurIdentiteVue fournisseur, boolean estActif, boolean estVisibleAuChoix) {
}
