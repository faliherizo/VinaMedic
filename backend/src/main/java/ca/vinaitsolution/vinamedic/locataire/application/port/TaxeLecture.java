package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.annotation.RegistrePlateforme;
import ca.vinaitsolution.vinamedic.locataire.application.vue.TaxeVue;

import java.util.List;

/** Taxes de la plateforme (ADR 0021), en portée plateforme. */
@RegistrePlateforme
public interface TaxeLecture {

    /** Taxes triées par rang puis par code, au plus {@link ReferentielBorne#MAXIMUM}. */
    @ReferentielBorne
    List<TaxeVue> toutes();
}
