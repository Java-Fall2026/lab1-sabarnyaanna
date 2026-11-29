package ua.bank;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.bank.io.DataLoader;
import ua.bank.io.DataLoader.LoadReport;
import ua.bank.model.BankBranch;
import ua.bank.model.Borrower;
import ua.bank.model.LoanContract;
import ua.bank.model.LoanType;
import ua.bank.repository.BorrowerRepository;
import ua.bank.repository.GenericRepository;
import ua.bank.repository.LoanContractRepository;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Starting Lab 6 application");

        GenericRepository<BankBranch> branchRepo = new GenericRepository<>("BankBranch", BankBranch::branchCode);
        BorrowerRepository borrowerRepo = new BorrowerRepository();
        LoanContractRepository contractRepo = new LoanContractRepository();
        DataLoader dataLoader = new DataLoader();

        Path dataDir = Files.exists(Path.of("src/main/resources/data"))
                ? Path.of("src/main/resources/data")
                : Path.of("data");

        Path jsonInput = dataDir.resolve("bank_data.json");
        Path yamlInput = dataDir.resolve("bank_data.yaml");
        Path brokenInput = dataDir.resolve("broken.json");
        Path missingInput = dataDir.resolve("missing.json");

        System.out.println("=== 1. Завантаження валідних даних із JSON ===");
        LoadReport jsonReport = dataLoader.loadJson(jsonInput, branchRepo, borrowerRepo, contractRepo);
        System.out.println("Завантажено записів із JSON: " + jsonReport.loadedCount());
        printRejectedEntries(jsonReport.rejectedEntries());

        System.out.println("\n=== 2. Завантаження додаткових даних із YAML ===");
        LoadReport yamlReport = dataLoader.loadYaml(yamlInput, branchRepo, borrowerRepo, contractRepo);
        System.out.println("Завантажено записів із YAML: " + yamlReport.loadedCount());
        printRejectedEntries(yamlReport.rejectedEntries());

        System.out.println("\n=== 3. Спроба завантажити пошкоджений файл (broken.json) ===");
        LoadReport brokenReport = dataLoader.loadJson(brokenInput, branchRepo, borrowerRepo, contractRepo);
        System.out.println("Завантажено записів із broken.json: " + brokenReport.loadedCount());
        printRejectedEntries(brokenReport.rejectedEntries());

        System.out.println("\n=== 4. Спроба завантажити відсутній файл (missing.json) ===");
        LoadReport missingReport = dataLoader.loadJson(missingInput, branchRepo, borrowerRepo, contractRepo);
        System.out.println("Завантажено записів із missing.json: " + missingReport.loadedCount());
        printRejectedEntries(missingReport.rejectedEntries());

        System.out.println("\n=== 5. Стан репозиторіїв після завантаження ===");
        System.out.println("Відділень у репозиторії: " + branchRepo.size());
        System.out.println("Позичальників у репозиторії: " + borrowerRepo.size());
        System.out.println("Кредитних договорів у репозиторії: " + contractRepo.size());

        System.out.println("\n=== 6. Модифікація репозиторіїв перед збереженням ===");
        BankBranch newBranch = BankBranch.of("BR-99", "Чернівці");
        branchRepo.add(newBranch);

        Borrower newBorrower = new Borrower("EE999000", "Марія Сабарня", LocalDate.of(1998, 7, 19), 52000.0);
        borrowerRepo.add(newBorrower);

        LoanContract newContract = new LoanContract(
                "LN-2026-99",
                newBorrower,
                newBranch,
                LoanType.MORTGAGE,
                750000.0,
                LocalDate.of(2026, 11, 30),
                84
        );
        contractRepo.add(newContract);
        System.out.println("Додано нове відділення: " + newBranch.branchCode() + " (" + newBranch.city() + ")");
        System.out.println("Додано нового позичальника: " + newBorrower.getFullName() + " (" + newBorrower.getPassportNum() + ")");
        System.out.println("Додано новий договір: " + newContract.contractId() + " на суму " + newContract.principalAmount() + " грн");

        System.out.println("\n=== 7. Збереження оновлених репозиторіїв у JSON та YAML ===");
        Path outputDir = Path.of("build", "output");
        Path savedJson = outputDir.resolve("updated_bank_data.json");
        Path savedYaml = outputDir.resolve("updated_bank_data.yaml");
        try {
            dataLoader.saveJson(savedJson, branchRepo, borrowerRepo, contractRepo);
            dataLoader.saveYaml(savedYaml, branchRepo, borrowerRepo, contractRepo);
            System.out.println("Оновлені дані успішно збережено у файл: " + savedJson);
            System.out.println("Оновлені дані успішно збережено у файл: " + savedYaml);
        } catch (IOException e) {
            log.error("Failed to save updated repository snapshots", e);
            System.out.println("Помилка під час збереження файлів: " + e.getMessage());
        }

        log.info("Lab 6 application finished");
    }

    private static void printRejectedEntries(List<String> rejectedEntries) {
        if (rejectedEntries.isEmpty()) {
            System.out.println("Відкинутих записів немає.");
        } else {
            System.out.println("Відкинуті записи (" + rejectedEntries.size() + "):");
            for (String entry : rejectedEntries) {
                System.out.println("  - " + entry);
            }
        }
    }
}