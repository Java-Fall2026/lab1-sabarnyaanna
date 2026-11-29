package ua.bank;

import java.time.LocalDate;
<<<<<<< HEAD
import java.util.List;
import java.util.Map;
=======
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
>>>>>>> 97d50b8 (Fix Lab 5 review remarks: multi-level comparators, compound searches, Optional findFirst, map/distinct/limit, TreeSet, Stream reuse, full Main demo)
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.io.BankCsvReader;
import ua.bank.model.BankBranch;
import ua.bank.model.Borrower;
import ua.bank.model.LoanContract;
import ua.bank.model.LoanType;
import ua.bank.repository.BorrowerRepository;
import ua.bank.repository.GenericRepository;
import ua.bank.repository.LoanContractRepository;
<<<<<<< HEAD
import ua.bank.repository.SortOrder;

/**
 * Application entry point for Lab 5 demonstrating Stream API sorting,
 * text and range filtering, grouping, and aggregation.
=======

/**
 * Entry point for Lab 5 demonstrating all sorting, filtering, Optional unwrapping,
 * Stream transformations, TreeSet natural ordering, and Stream single-use enforcement.
>>>>>>> 97d50b8 (Fix Lab 5 review remarks: multi-level comparators, compound searches, Optional findFirst, map/distinct/limit, TreeSet, Stream reuse, full Main demo)
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
<<<<<<< HEAD
        log.info("Starting application (Lab 5: Stream API, Comparable/Comparator, Aggregation)");

        // 1. Load data from CSV files
        List<BankBranch> branches = BankCsvReader.readBranches("data/branches.csv");
        List<Borrower> csvBorrowers = BankCsvReader.readBorrowers("data/borrowers.csv");

=======
        log.info("Starting Lab 5 application");

        GenericRepository<BankBranch> branchRepo = new GenericRepository<>("BankBranch", BankBranch::branchCode);
>>>>>>> 97d50b8 (Fix Lab 5 review remarks: multi-level comparators, compound searches, Optional findFirst, map/distinct/limit, TreeSet, Stream reuse, full Main demo)
        BorrowerRepository borrowerRepo = new BorrowerRepository();
        borrowerRepo.addAll(csvBorrowers);

        LoanContractRepository contractRepo = new LoanContractRepository();
        if (!branches.isEmpty() && borrowerRepo.size() >= 2) {
            List<Borrower> allBorrowers = borrowerRepo.findAll();
            BankBranch b1 = branches.get(0);
            BankBranch b2 = branches.size() > 1 ? branches.get(1) : b1;

<<<<<<< HEAD
            contractRepo.add(new LoanContract("LN-2026-03", allBorrowers.get(0), b1, LoanType.MORTGAGE,
                    800000.0, LocalDate.of(2026, 3, 10), 120));
            contractRepo.add(new LoanContract("LN-2026-01", allBorrowers.get(1), b2, LoanType.AUTO,
                    450000.0, LocalDate.of(2026, 1, 15), 48));
            contractRepo.add(new LoanContract("LN-2026-02", allBorrowers.get(0), b1, LoanType.CONSUMER,
                    120000.0, LocalDate.of(2026, 2, 20), 24));
        }

        // 2. Demonstrate findAllSortedByIdentity(ASC)
        System.out.println("=== Договори, відсортовані за identity (ASC) ===");
        contractRepo.findAllSortedByIdentity(SortOrder.ASC)
                .forEach(c -> System.out.println(c.contractId() + " (" + c.loanType() + "): " + c.principalAmount()));

        // 3. Demonstrate borrower sorting
        System.out.println("\n=== Позичальники, відсортовані за доходом (DESC) ===");
        borrowerRepo.findAllSortedByIncome(SortOrder.DESC)
                .forEach(b -> System.out.println(b.getPassportNum() + " | " + b.getFullName() + " | " + b.getMonthlyIncome()));

        // 4. Demonstrate text search
        System.out.println("\n=== Текстовий пошук позичальників за підрядком 'ов' ===");
        borrowerRepo.searchByNameContaining("ов")
                .forEach(System.out::println);

        // 5. Demonstrate groupByLoanType
        System.out.println("\n=== Групування договорів за типом кредиту (groupByLoanType) ===");
        Map<LoanType, List<LoanContract>> grouped = contractRepo.groupByLoanType();
        grouped.forEach((type, list) -> System.out.println(type + " -> " + list.size() + " договорів"));

        // 6. Demonstrate aggregation
        System.out.println("\n=== Загальна сума кредитів ===");
        System.out.println("Загальний портфель: " + contractRepo.getTotalPrincipalAmount());
        System.out.println("Статистика доходів позичальників: " + borrowerRepo.getIncomeStatistics());

        log.info("Application finished successfully");
=======
        BankBranch kyivMain = BankBranch.of("BR-01", "Київ");
        BankBranch kyivPodil = BankBranch.of("BR-02", "Київ");
        BankBranch lviv = BankBranch.of("BR-03", "Львів");
        BankBranch odesa = BankBranch.of("BR-04", "Одеса");

        branchRepo.add(kyivMain);
        branchRepo.add(kyivPodil);
        branchRepo.add(lviv);
        branchRepo.add(odesa);

        Borrower olena = new Borrower("AA111222", "Олена Ковальчук", LocalDate.of(1995, 5, 14), 45000.0);
        Borrower taras = new Borrower("BB333444", "Тарас Бондар", LocalDate.of(1988, 9, 22), 65000.0);
        Borrower iryna = new Borrower("CC555666", "Ірина Мельник", LocalDate.of(1992, 3, 10), 65000.0);
        Borrower andriy = new Borrower("DD777888", "Андрій Шевченко", LocalDate.of(1984, 11, 3), 28000.0);

        borrowerRepo.add(olena);
        borrowerRepo.add(taras);
        borrowerRepo.add(iryna);
        borrowerRepo.add(andriy);

        contractRepo.add(new LoanContract("LN-2026-03", olena, kyivMain, LoanType.MORTGAGE, 900000.0, LocalDate.of(2026, 4, 10), 120));
        contractRepo.add(new LoanContract("LN-2026-01", taras, lviv, LoanType.AUTO, 450000.0, LocalDate.of(2026, 2, 15), 36));
        contractRepo.add(new LoanContract("LN-2026-04", iryna, kyivPodil, LoanType.MORTGAGE, 900000.0, LocalDate.of(2026, 5, 20), 60));
        contractRepo.add(new LoanContract("LN-2026-02", andriy, odesa, LoanType.CONSUMER, 120000.0, LocalDate.of(2026, 3, 1), 24));

        // 1. Natural sorting (Comparable)
        System.out.println("=== 1. Natural Sorting (Comparable) ===");
        borrowerRepo.sortNaturally().forEach(b -> System.out.println("  " + b));

        // 2. Identity sorting (ascending and descending)
        System.out.println("\n=== 2. Identity Sorting (Ascending & Descending) ===");
        System.out.println("  Ascending IDs : " + contractRepo.sortByIdentity().stream().map(LoanContract::contractId).toList());
        System.out.println("  Descending IDs: " + contractRepo.sortByIdentityDesc().stream().map(LoanContract::contractId).toList());

        // 3. Multi-level comparators (reversed + thenComparing)
        System.out.println("\n=== 3. Multi-Level Sorting (Income DESC, then Full Name ASC) ===");
        borrowerRepo.sortByIncomeDescThenNameAsc()
                .forEach(b -> System.out.printf("  %.2f UAH - %s%n", b.getMonthlyIncome(), b.getFullName()));

        System.out.println("\n=== 3b. Multi-Level Sorting (Amount DESC, then Term ASC) ===");
        contractRepo.sortByAmountDescThenTermAsc()
                .forEach(c -> System.out.printf("  %s: %.2f UAH, %d months%n",
                        c.contractId(), c.principalAmount(), c.termMonths()));

        System.out.println("\n=== 3c. Multi-Level Sorting Branches (City DESC, then Code ASC) ===");
        branchRepo.sortWith(Comparator.comparing(BankBranch::city).reversed().thenComparing(BankBranch::branchCode))
                .forEach(b -> System.out.println("  " + b.city() + " - " + b.branchCode()));

        // 4. Range search and compound (two-condition) search
        System.out.println("\n=== 4. Range & Compound Criteria Search ===");
        List<Borrower> midIncome = borrowerRepo.findByIncomeRange(40000.0, 70000.0);
        System.out.println("  Borrowers with income [40000..70000]: " + midIncome.size());

        List<LoanContract> bigMortgages = contractRepo.findByLoanTypeAndMinAmount(LoanType.MORTGAGE, 500000.0);
        System.out.println("  Mortgages >= 500000 UAH: " + bigMortgages.size());

        // 5. Stream transformations: map, distinct, limit
        System.out.println("\n=== 5. Stream Transformations (map, distinct, limit) ===");
        List<String> distinctCities = branchRepo.findAll().stream()
                .map(BankBranch::city)
                .distinct()
                .sorted()
                .toList();
        System.out.println("  Distinct branch cities : " + distinctCities);
        System.out.println("  Top-2 earners          : " + borrowerRepo.findTopEarnerNames(2));
        System.out.println("  Top-2 largest contracts: " + contractRepo.findTopContractIdsByAmount(2));

        // 6. Optional unwrapping via orElse / orElseGet (present & absent cases)
        System.out.println("\n=== 6. Optional Unwrapping (orElse / orElseGet) ===");
        Borrower existing = borrowerRepo.findByIdentity("AA111222")
                .orElseGet(() -> new Borrower("ZZ000000", "Fallback Borrower", LocalDate.of(1990, 1, 1), 10000.0));
        System.out.println("  Found existing borrower: " + existing.getFullName());

        String missingBranchCity = branchRepo.findAll().stream()
                .filter(b -> b.city().equalsIgnoreCase("Харків"))
                .findFirst()
                .map(BankBranch::city)
                .orElse("Default City (Київ)");
        System.out.println("  Missing city via orElse: " + missingBranchCity);

        Borrower missingBorrower = borrowerRepo.findFirstByNameContaining("Неіснуючий")
                .orElseGet(() -> new Borrower("ZZ999999", "Default Guest", LocalDate.of(1990, 1, 1), 15000.0));
        System.out.println("  Missing borrower via orElseGet: " + missingBorrower.getFullName());

        // 7. TreeSet automatic ordering via Comparable
        System.out.println("\n=== 7. TreeSet Natural Ordering ===");
        Set<LoanContract> sortedContractSet = new TreeSet<>(contractRepo.findAll());
        sortedContractSet.forEach(c -> System.out.println("  TreeSet item: " + c.contractId() + " (" + c.principalAmount() + ")"));

        // 8. Stream single-use demonstration (IllegalStateException on reuse)
        System.out.println("\n=== 8. Stream Single-Use Demonstration ===");
        Stream<Borrower> borrowerStream = borrowerRepo.findAll().stream().filter(b -> b.getMonthlyIncome() > 30000.0);
        long highEarnersCount = borrowerStream.count();
        System.out.println("  First terminal operation count(): " + highEarnersCount);
        try {
            borrowerStream.toList();
        } catch (IllegalStateException e) {
            System.out.println("  Caught expected exception on Stream reuse: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }

        log.info("Lab 5 application completed successfully");
>>>>>>> 97d50b8 (Fix Lab 5 review remarks: multi-level comparators, compound searches, Optional findFirst, map/distinct/limit, TreeSet, Stream reuse, full Main demo)
    }
}