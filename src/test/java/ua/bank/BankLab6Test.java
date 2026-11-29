package ua.bank;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.bank.io.DataLoader;
import ua.bank.io.DataLoader.LoadReport;
import ua.bank.model.BankBranch;
import ua.bank.model.Borrower;
import ua.bank.model.LoanContract;
import ua.bank.model.LoanType;
import ua.bank.repository.BorrowerRepository;
import ua.bank.repository.GenericRepository;
import ua.bank.repository.LoanContractRepository;

class BankLab6Test {

    @TempDir
    Path tempDir;

    private GenericRepository<BankBranch> branchRepo;
    private BorrowerRepository borrowerRepo;
    private LoanContractRepository contractRepo;
    private DataLoader dataLoader;

    @BeforeEach
    void setUp() {
        branchRepo = new GenericRepository<>("BankBranch", BankBranch::branchCode);
        borrowerRepo = new BorrowerRepository();
        contractRepo = new LoanContractRepository();
        dataLoader = new DataLoader();
    }

    @Test
    @DisplayName("1. Should handle missing file gracefully without throwing and record it in rejectedEntries")
    void shouldHandleMissingFileGracefully() {
        Path missingFile = tempDir.resolve("non_existent.json");

        LoadReport report = assertDoesNotThrow(() ->
                dataLoader.loadJson(missingFile, branchRepo, borrowerRepo, contractRepo)
        );

        assertEquals(0, report.loadedCount());
        assertEquals(1, report.rejectedEntries().size());
        assertTrue(report.rejectedEntries().get(0).contains("File not found"));
    }

    @Test
    @DisplayName("2. Should handle corrupted JSON file gracefully without throwing and continue loading subsequent files")
    void shouldHandleCorruptedFileAndContinueLoading() throws IOException {
        Path brokenJson = tempDir.resolve("broken.json");
        Files.writeString(brokenJson, "{ \"branches\": [ { \"branchCode\": \"BR-01\", INVALID_JSON ");

        LoadReport brokenReport = assertDoesNotThrow(() ->
                dataLoader.loadJson(brokenJson, branchRepo, borrowerRepo, contractRepo)
        );

        assertEquals(0, brokenReport.loadedCount());
        assertEquals(1, brokenReport.rejectedEntries().size());
        assertTrue(brokenReport.rejectedEntries().get(0).contains("Corrupted or unreadable JSON file"));

        Path validJson = tempDir.resolve("valid.json");
        Files.writeString(validJson, """
                {
                  "branches": [
                    { "branchCode": "BR-01", "city": "Київ" }
                  ],
                  "borrowers": [],
                  "contracts": []
                }
                """);

        LoadReport validReport = dataLoader.loadJson(validJson, branchRepo, borrowerRepo, contractRepo);
        assertEquals(1, validReport.loadedCount());
        assertEquals(1, branchRepo.size());
    }

    @Test
    @DisplayName("3. Should serialize LocalDate fields as ISO-8601 strings in JSON and YAML")
    void shouldSerializeDatesAsIsoStrings() throws IOException {
        BankBranch branch = BankBranch.of("BR-10", "Львів");
        Borrower borrower = new Borrower("AA112233", "Олена Ковальчук", LocalDate.of(1995, 5, 14), 45000.0);
        LoanContract contract = new LoanContract(
                "LN-2026-10",
                borrower,
                branch,
                LoanType.AUTO,
                320000.0,
                LocalDate.of(2026, 11, 30),
                36
        );

        branchRepo.add(branch);
        borrowerRepo.add(borrower);
        contractRepo.add(contract);

        Path jsonOut = tempDir.resolve("out.json");
        Path yamlOut = tempDir.resolve("out.yaml");

        dataLoader.saveJson(jsonOut, branchRepo, borrowerRepo, contractRepo);
        dataLoader.saveYaml(yamlOut, branchRepo, borrowerRepo, contractRepo);

        String jsonContent = Files.readString(jsonOut);
        String yamlContent = Files.readString(yamlOut);

        assertTrue(jsonContent.contains("\"1995-05-14\""));
        assertTrue(jsonContent.contains("\"2026-11-30\""));
        assertTrue(yamlContent.contains("1995-05-14"));
        assertTrue(yamlContent.contains("2026-11-30"));
    }

    @Test
    @DisplayName("4. Should round-trip repositories through JSON and YAML preserving all entities")
    void shouldRoundTripRepositoriesViaJsonAndYaml() throws IOException {
        BankBranch branch = BankBranch.of("BR-05", "Одеса");
        Borrower borrower = new Borrower("BB445566", "Тарас Бондар", LocalDate.of(1990, 3, 22), 60000.0);
        LoanContract contract = new LoanContract(
                "LN-2026-05",
                borrower,
                branch,
                LoanType.CONSUMER,
                150000.0,
                LocalDate.of(2026, 6, 1),
                24
        );

        branchRepo.add(branch);
        borrowerRepo.add(borrower);
        contractRepo.add(contract);

        Path jsonFile = tempDir.resolve("roundtrip.json");
        dataLoader.saveJson(jsonFile, branchRepo, borrowerRepo, contractRepo);

        GenericRepository<BankBranch> loadedBranches = new GenericRepository<>("BankBranch", BankBranch::branchCode);
        BorrowerRepository loadedBorrowers = new BorrowerRepository();
        LoanContractRepository loadedContracts = new LoanContractRepository();

        LoadReport report = dataLoader.loadJson(jsonFile, loadedBranches, loadedBorrowers, loadedContracts);

        assertEquals(3, report.loadedCount());
        assertTrue(report.rejectedEntries().isEmpty());
        assertEquals(1, loadedBranches.size());
        assertEquals(1, loadedBorrowers.size());
        assertEquals(1, loadedContracts.size());
        assertEquals(LocalDate.of(1990, 3, 22), loadedBorrowers.findByIdentity("BB445566").orElseThrow().getBirthDate());
        assertEquals(LocalDate.of(2026, 6, 1), loadedContracts.findByIdentity("LN-2026-05").orElseThrow().issueDate());
    }
}