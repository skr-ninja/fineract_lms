package org.apache.fineract.portfolio.loanaccount.domain.config;

import org.apache.fineract.portfolio.loanaccount.domain.LoanScheduleGenerationHook;
import org.apache.fineract.portfolio.loanaccount.domain.hooks.SplitPrincipalInterestRepaymentScheduleHook;
import org.apache.fineract.portfolio.loanaccount.service.LoanUtilService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for registering custom loan schedule generation hooks
 */
@Configuration
public class LoanScheduleHookConfiguration {
    
    @Bean
    @ConditionalOnProperty(name = "loan.schedule.type", havingValue = "split-principal-interest")
    public LoanScheduleGenerationHook splitPrincipalInterestHook(LoanUtilService loanUtilService) {
        return new SplitPrincipalInterestRepaymentScheduleHook(loanUtilService);
    }
}
