package ca.vinaitsolution.vinamedic.consommation.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le calcul demandé lirait ou rendrait plus de lignes que ses bornes (ADR 0047) : réduire la période ou la population. */
public class VolumeDepasse extends RegleMetierViolee {

    public static final String CODE = "consommation.volume.depasse";

    public VolumeDepasse() {
        super(CODE);
    }
}
