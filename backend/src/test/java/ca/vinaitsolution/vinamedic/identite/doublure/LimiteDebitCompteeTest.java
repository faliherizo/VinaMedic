package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.identite.application.port.LimiteDebit;

class LimiteDebitCompteeTest implements LimiteDebitContrat {

    private final LimiteDebitComptee limite = new LimiteDebitComptee(MAXIMUM_DU_CONTRAT);

    @Override
    public LimiteDebit limite() {
        return limite;
    }
}
