package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;

/** Rendu d'une note en PDF/A-2b balisé, avec codes à barres Code 128 (EF-16, ADR 0054). */
public interface RenduNotePdf {

    byte[] produire(DocumentNoteVue document);
}
