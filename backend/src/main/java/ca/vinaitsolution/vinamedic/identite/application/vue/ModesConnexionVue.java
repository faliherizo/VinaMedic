package ca.vinaitsolution.vinamedic.identite.application.vue;


/** Modes de connexion offerts par l'organisme (EF-30) : compte local, annuaire, ou les deux. */
public record ModesConnexionVue(boolean locale, boolean annuaire) {
}
