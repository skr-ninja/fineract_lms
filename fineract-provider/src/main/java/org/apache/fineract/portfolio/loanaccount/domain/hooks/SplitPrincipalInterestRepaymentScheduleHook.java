package org.apache.fineract.portfolio.loanaccount.domain.hooks;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

import org.apache.fineract.infrastructure.core.service.DateUtils;
import org.apache.fineract.portfolio.loanaccount.domain.Loan;
import org.apache.fineract.portfolio.loanaccount.domain.LoanRepaymentScheduleInstallment;
import org.apache.fineract.portfolio.loanaccount.domain.LoanScheduleGenerationHook;
import org.apache.fineract.portfolio.loanaccount.domain.LoanTransaction;
import org.apache.fineract.portfolio.loanaccount.service.LoanUtilService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Custom hook to split principal and interest payments in a loan schedule
 * - Principal due on same day as disbursement each month
 * - Interest due on last day of each month
 */
@Component
public class SplitPrincipalInterestRepaymentScheduleHook implements LoanScheduleGenerationHook {

    private final LoanUtilService loanUtilService;

    @Autowired
    public SplitPrincipalInterestRepaymentScheduleHook(final LoanUtilService loanUtilService) {
        this.loanUtilService = loanUtilService;
    }

    @Override
    public void onGenerateSchedule(Loan loan, List<LoanRepaymentScheduleInstallment> installments) {
        if (installments == null || installments.isEmpty()) {
            return;
        }

        LocalDate disbursementDate = loan.getDisbursementDate().toLocalDate();
        int disbursalDayOfMonth = disbursementDate.getDayOfMonth();
        
        List<LoanRepaymentScheduleInstallment> newInstallments = new ArrayList<>();
        
        for (LoanRepaymentScheduleInstallment installment : installments) {
            LocalDate dueDate = installment.getDueDate().toLocalDate();
            LocalDate principalDueDate = getDateWithSpecificDay(dueDate, disbursalDayOfMonth);
            LocalDate interestDueDate = dueDate.with(TemporalAdjusters.lastDayOfMonth());
            
            // Create principal-only installment
            LoanRepaymentScheduleInstallment principalInstallment = new LoanRepaymentScheduleInstallment(
                    loan, installment.getInstallmentNumber() * 2 - 1, 
                    installment.getFromDate(), DateUtils.getLocalDateOfTenant(principalDueDate),
                    installment.getPrincipalAmount(), BigDecimal.ZERO, 
                    BigDecimal.ZERO, BigDecimal.ZERO, false, null, null);
            
            // Create interest-only installment
            LoanRepaymentScheduleInstallment interestInstallment = new LoanRepaymentScheduleInstallment(
                    loan, installment.getInstallmentNumber() * 2, 
                    DateUtils.getLocalDateOfTenant(principalDueDate), DateUtils.getLocalDateOfTenant(interestDueDate),
                    BigDecimal.ZERO, installment.getInterestAmount(),
                    BigDecimal.ZERO, BigDecimal.ZERO, false, null, null);
            
            newInstallments.add(principalInstallment);
            newInstallments.add(interestInstallment);
        }
        
        // Replace original installments with our new split installments
        installments.clear();
        installments.addAll(newInstallments);
        
        // Update loan summary
        loan.updateLoanSummaryDerivedFields();
    }
    
    @Override
    public void onRestructureSchedule(Loan loan, List<LoanRepaymentScheduleInstallment> installments, 
            List<LoanTransaction> transactions) {
        onGenerateSchedule(loan, installments);
    }
    
    /**
     * Helper method to get a date with a specific day of month
     * If the day exceeds the maximum days in the month, it will return the last day of that month
     */
    private LocalDate getDateWithSpecificDay(LocalDate date, int dayOfMonth) {
        int maxDaysInMonth = date.lengthOfMonth();
        int actualDay = Math.min(dayOfMonth, maxDaysInMonth);
        return LocalDate.of(date.getYear(), date.getMonth(), actualDay);
    }
}
