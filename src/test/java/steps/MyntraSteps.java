
package steps;

import Base.DriverFactory;
import pages.HomePage;
import pages.ResultsPage;
import io.cucumber.java.en.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static org.testng.Assert.assertTrue;

import java.util.List;

public class MyntraSteps {

    private static final Logger log = LogManager.getLogger(MyntraSteps.class);

    private HomePage home;
    private ResultsPage results;

    @Given("I open the Myntra homepage")
    public void i_open_the_myntra_homepage() {
        int waitSec = Integer.parseInt(Hooks.config.getProperty("explicitWait", "20"));
        String baseUrl = Hooks.config.getProperty("baseUrl");

        log.info("Initializing pages with waitSec={} and opening URL={}", waitSec, baseUrl);
        home = new HomePage(DriverFactory.getDriver(), waitSec);
        results = new ResultsPage(DriverFactory.getDriver(), waitSec);

        home.open(baseUrl);
    }


//@When("I search from csv {string} row {int}")
//public void i_search_from_csv_row(String resourcePath, Integer rowNum) {
//    // Expect: resourcePath like "testdata/searchData.csv" (DO NOT prefix with src/test/resources)
//    System.out.println("[STEP] Reading CSV from: " + resourcePath + " row: " + rowNum);
//
//   // java.util.Map<String,String> row =
//            //utils.CsvReader.getRow(resourcePath, rowNum);
//
//    String term = row.getOrDefault("term", "").trim();
//    if (term.isEmpty()) {
//        // Small pause so you can see browser remains before failing
//        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
//        throw new RuntimeException("'term' column empty at row " + rowNum + " in " + resourcePath);
//    }
//
//    home.searchFor(term);
//}


    @When("I search for {string}")
    public void i_search_for(String term) {
        log.info("Searching for term='{}'", term);
        home.searchFor(term);
    }








    // Optional: Excel-driven search
//    @When("I search from excel {string} sheet {string} row {int}")
//    public void i_search_from_excel(String relativePath, String sheet, Integer rowNum) {
//        log.info("Reading Excel: path={}, sheet={}, row={}", relativePath, sheet, rowNum);
//        List<Map<String, String>> rows =
//                ExcelReader.readSheet("src/test/resources/" + relativePath, sheet);
//
//        if (rows.isEmpty() || rowNum < 1 || rowNum > rows.size()) {
//            throw new RuntimeException("Invalid row number. Found rows: " + rows.size());
//        }
//        String term = rows.get(rowNum - 1).getOrDefault("term", "").trim();
//        if (term.isEmpty()) throw new RuntimeException("'term' column empty at row " + rowNum);
//
//        log.info("Searching using Excel term='{}'", term);
//        home.searchFor(term);
//    }

    @When("I apply kids t shirt filter")
    public void i_apply_kids_t_shirt_filter() {
        log.info("Applying Boys/Kids filter…");
        results.applyKidsFilter();            // or results.applyBoysOrKidsFilter();
        log.info("Boys/Kids filter applied.");
    }

    @When("I move price slider to low range")
    public void i_move_price_slider_to_low_range() {
        log.info("Adjusting price to low range…");
        results.moveMaxPriceToLowRange();     // internally: slider → bucket → sort fallback
        log.info("Price adjusted to low range.");
    }

    // Optional slow cart flow (use if in your scenario)
    @When("I open first product and add to bag")
    public void i_open_first_product_and_add_to_bag() {
        log.info("Opening first product and adding to bag…");
        results.openFirstProduct();
        results.addToBag();
        log.info("Product added to bag.");
    }

    @When("I go to bag")
    public void i_go_to_bag() {
        log.info("Navigating to bag…");
        results.goToBag();
        log.info("Arrived at bag.");
    }

    @Then("I should see kids related results")
    public void i_should_see_kids_related_results() {
        log.info("Verifying boys/kids related results…");
        assertTrue(results.isKidsFilterApplied(),
                "Boys/Kids filter not applied or results not visible.");
        log.info("Verification passed: kids filter/result visible.");
    }
}
