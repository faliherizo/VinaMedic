package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.annotation.RegistrePlateforme;
import ca.vinaitsolution.vinamedic.locataire.application.vue.PrefactureVue;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.Periode;

import java.util.List;

/** Préfactures d'une période, tous tenants confondus (ADR 0021), en portée plateforme. */
@RegistrePlateforme
public interface PrefactureLecture {

    /** Préfactures triées par code de tenant, au plus {@link ReferentielBorne#MAXIMUM}. */
    @ReferentielBorne
    List<PrefactureVue> parPeriode(Periode periode);
}
