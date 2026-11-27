package ca.vinaitsolution.vinamedic.locataire.doublure;

import ca.vinaitsolution.vinamedic.locataire.domaine.entite.Prefacture;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.CodeTaxe;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.DefinitionTaxe;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.DetailPrefacture;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.EntetePrefacture;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.LignePrefacture;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.LigneTaxe;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.Montant;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.Periode;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.PrefactureId;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.Taux;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.TaxeAppliquee;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.TaxeId;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.TenantFacture;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.TypeLigne;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Taxes et préfactures d'essai (MT-10 c) : TPS de 5 %, abonnement de 1 000 $. */
public final class FacturationFabrique {

    public static final Periode NOVEMBRE = Periode.saisie("2026-11");

    private FacturationFabrique() {
    }

    public static Taxe taxe(String code, String taux, int ordre) {
        return new Taxe(new TaxeId(UUID.randomUUID()), new CodeTaxe(code),
                new DefinitionTaxe("Taxe " + code, new Taux(new BigDecimal(taux)), ordre, true));
    }

    public static Prefacture brouillon(UUID tenant, Periode periode) {
        Montant abonnement = new Montant(new BigDecimal("1000"));
        DetailPrefacture detail = new DetailPrefacture(List.of(LignePrefacture.de(TypeLigne.ABONNEMENT, "essentielle", 1, abonnement)),
                List.of(new LigneTaxe(new TaxeAppliquee("TPS", "TPS", new Taux(new BigDecimal("5"))), new Montant(new BigDecimal("50")))));
        return Prefacture.brouillon(new EntetePrefacture(new PrefactureId(UUID.randomUUID()), periode,
                new TenantFacture(tenant, "c-" + tenant.toString().substring(0, 8), "Tenant facturé")), detail);
    }
}
