package com.erp.rh.paie;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class PaieConfig {

    @Bean
    ParametresPaie parametresPaie(
            @Value("${erp.paie.taux-cnss-salarie:0.0918}") BigDecimal tauxCnssSalarie,
            @Value("${erp.paie.taux-cnss-patronal:0.1657}") BigDecimal tauxCnssPatronal,
            @Value("${erp.paie.taux-css:0.01}") BigDecimal tauxCss) {
        ParametresPaie d = ParametresPaie.parDefaut();
        return new ParametresPaie(tauxCnssSalarie, tauxCnssPatronal, tauxCss,
                d.tauxFraisProfessionnels(), d.plafondFraisProfessionnels(),
                d.deductionChefDeFamille(), d.deductionParEnfant(), d.maxEnfantsDeductibles(),
                d.joursBaseMensuelle(), d.bareme());
    }
}
