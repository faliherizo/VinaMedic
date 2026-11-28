package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;

/** La doublure respecte le contrat des adaptateurs (LSP). */
class ConversionUnitesMemoireTest implements ConversionUnitesContrat {

    private final ConversionUnitesMemoire memoire = new ConversionUnitesMemoire();

    @Override
    public ConversionUniteRepository conversions() {
        return memoire;
    }

    @Override
    public ConversionUniteLecture lecture() {
        return memoire;
    }
}
