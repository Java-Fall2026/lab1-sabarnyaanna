package ua.bank.model;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;

public record LoanContract(
        String contractId,
        Borrower borrower,
        BankBranch branch,
        LoanType loanType,
        double principalAmount,
        LocalDate issueDate,
        int termMonths
) implements Comparable<LoanContract> {

    public LoanContract {
        if (contractId == null || contractId.trim().isEmpty()) {
            throw new IllegalArgumentException("contractId must not be blank");
        }
        Objects.requireNonNull(borrower, "borrower must not be null");
        Objects.requireNonNull(branch, "branch must not be null");
        Objects.requireNonNull(loanType, "loanType must not be null");
        if (principalAmount <= 0) {
            throw new IllegalArgumentException("principalAmount must be positive");
        }
        Objects.requireNonNull(issueDate, "issueDate must not be null");
        if (termMonths <= 0) {
            throw new IllegalArgumentException("termMonths must be positive");
        }
        contractId = contractId.trim();
    }

    @Override
    public int compareTo(LoanContract other) {
        Objects.requireNonNull(other, "other LoanContract must not be null");
        return Comparator.comparing(LoanContract::contractId)
                .thenComparing(LoanContract::issueDate)
                .thenComparingDouble(LoanContract::principalAmount)
                .thenComparingInt(LoanContract::termMonths)
                .thenComparing(LoanContract::loanType)
                .thenComparing(LoanContract::borrower)
                .thenComparing(c -> c.branch().branchCode())
                .compare(this, other);
    }
}