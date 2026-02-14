
package pages;

import utils.UI;
import utils.WaitUtils;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.*;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ResultsPage {
    private final WebDriver driver;
    private final WaitUtils wait;
    private final WebDriverWait shortWait;

    public ResultsPage(WebDriver driver, int waitSec) {
        this.driver = driver;
        this.wait = new WaitUtils(driver, waitSec);
        this.shortWait = new WebDriverWait(driver, Duration.ofSeconds(Math.max(5, waitSec / 2)));
    }

    // ===== Common locators =====
    private final By anyProductCard = By.cssSelector("li.product-base, .product-productMetaInfo");
    private final By genderHeader = By.xpath("//div[contains(@class,'vertical-filters') or contains(@class,'search-leftContainer')]//div[.//span[normalize-space()='Gender' or contains(.,'Gender')]]");
    private final By categoryHeader = By.xpath("//div[contains(@class,'vertical-filters') or contains(@class,'search-leftContainer')]//div[.//span[normalize-space()='Category' or contains(.,'Category')]]");
    private final By priceHeader = By.xpath("//div[contains(@class,'vertical-filters') or contains(@class,'search-leftContainer')]//div[.//span[normalize-space()='PRICE' or normalize-space()='Price' or contains(.,'Price')]]");
    private final By sortDrop = By.xpath("//div[contains(@class,'sort-sortBy') or contains(.,'Sort by')]");
    private final By priceLowToHigh = By.xpath(
        "//*[contains(@class,'sort') or name()='li' or name()='span' or name()='div']" +
        "[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'price: low to high')]"
    );

    private By filterLabel(String text) {
        return By.xpath(
            "//label[normalize-space()='" + text + "']" +
            "|//label[.//div[normalize-space()='" + text + "']]" +
            "|//ul[contains(@class,'gender-list') or contains(@class,'list')]//label[contains(normalize-space(),'" + text + "')]"
        );
    }
    private By appliedChip(String text) {
        return By.xpath(
            "//div[contains(@class,'filter-summary-filter') or contains(@class,'filter-summary')]//span[normalize-space()='" + text + "']" +
            "|//div[contains(@class,'filter-summary-tag')]//span[contains(.,'" + text + "')]"
        );
    }

    // ===== Kids/Boys filter =====
    public void applyKidsFilter() {
        waitForGridVisible();
        tryExpand(genderHeader);
        tryExpand(categoryHeader);

        By[] boys = new By[] {
            By.xpath("//label[normalize-space()='Boys']"),
            By.xpath("//label[normalize-space()='Boys (2-6Y)']"),
            By.xpath("//label[normalize-space()='Boys (7-14Y)']"),
            By.xpath("//label[contains(normalize-space(),'Boys')]"),
            By.xpath("//ul[contains(@class,'gender-list') or contains(@class,'list')]//label[contains(.,'Boys')]"),
            By.xpath("//label[normalize-space()='Kids' or contains(normalize-space(),'Kids')]")
        };

        if (!clickOneOf(boys)) throw new RuntimeException("Boys/Kids filter not found.");
        waitForGridRefresh();
    }
    public void applyBoysOrKidsFilter() { applyKidsFilter(); }
    public boolean isKidsFilterApplied() {
        try {
            if (!driver.findElements(appliedChip("Boys")).isEmpty()) return true;
            if (!driver.findElements(appliedChip("Kids")).isEmpty()) return true;
        } catch (Exception ignored) {}
        String src = driver.getPageSource().toLowerCase();
        return src.contains("boys") || src.contains("kids");
    }

    // ===== PRICE: slider → bucket → sort (final fallback) =====
    public void moveMaxPriceToLowRange() {
        moveMaxPriceSliderToPercentFromLeft(20);
    }

    public void moveMaxPriceSliderToPercentFromLeft(int percentFromLeft) {
        int p = Math.max(0, Math.min(100, percentFromLeft));
        ensurePriceSectionOpen();

        // 1) Try input[type=range] — set via JS (most reliable if present)
        if (setPriceRangeViaInput(p)) { waitForGridRefresh(); return; }

        // 2) Try dragging right handle
        if (dragRightHandleToPercent(p)) { waitForGridRefresh(); return; }

        // 3) Try lowest price bucket (0 to ₹xxx)
        if (clickLowestPriceBucket()) { waitForGridRefresh(); return; }

        // 4) Sort fallback — guarantees lowest first
        sortByPriceLowToHigh();
        waitForGridRefresh();
    }

    private void ensurePriceSectionOpen() {
        waitForGridVisible();
        for (int i = 0; i < 5; i++) {
            tryExpand(priceHeader);
            if (isPresent(priceHeader)) {
                wait.scrollIntoView(priceHeader);
                UI.pause(250);
                if (hasAnyPriceUI()) return;
            }
            ((JavascriptExecutor) driver).executeScript("window.scrollBy(0, 220);");
            UI.pause(200);
        }
    }
    private boolean hasAnyPriceUI() {
        boolean slider = !driver.findElements(By.cssSelector(".rc-slider, .rc-slider-handle, .noUi-target, [role='slider'], input[type='range']")).isEmpty();
        boolean buckets = !driver.findElements(By.xpath("//label[contains(.,'₹') or contains(.,'Rs') or contains(.,'to') or contains(.,'-')]")).isEmpty();
        return slider || buckets;
    }

    // ---- Strategy 1: input[type=range] via JS ----
    private boolean setPriceRangeViaInput(int percentFromLeft) {
        try {
            SearchContext ctx;
            try { ctx = driver.findElement(priceHeader); } catch (Exception e) { ctx = driver; }
            List<WebElement> inputs = ctx.findElements(By.cssSelector("input[type='range']"));
            if (inputs.isEmpty()) return false;

            // rightmost input as MAX
            WebElement maxInput = inputs.get(0);
            int maxX = maxInput.getLocation().x;
            for (WebElement in : inputs) {
                if (in.isDisplayed() && in.getLocation().x > maxX) { maxX = in.getLocation().x; maxInput = in; }
            }

            String min = attrOr(maxInput, "min", "0");
            String max = attrOr(maxInput, "max", "100");
            double minVal = parseD(min), maxVal = parseD(max);
            double target = minVal + (maxVal - minVal) * (percentFromLeft / 100.0);

            ((JavascriptExecutor) driver).executeScript(
                "const el=arguments[0], val=arguments[1];" +
                "el.value = val;" +
                "el.setAttribute('value', val);" +
                "el.dispatchEvent(new Event('input', {bubbles:true}));" +
                "el.dispatchEvent(new Event('change', {bubbles:true}));", maxInput, target);
            UI.pause(500);
            return true;
        } catch (Exception ignored) {}
        return false;
    }
    private String attrOr(WebElement el, String attr, String def) {
        try { String v = el.getAttribute(attr); return (v==null||v.isEmpty())?def:v; } catch (Exception e) { return def; }
    }
    private double parseD(String s){ try { return Double.parseDouble(s); } catch(Exception e){ return 0; } }

    // ---- Strategy 2: drag right handle ----
    private boolean dragRightHandleToPercent(int percentFromLeft) {
        try {
            WebElement track = findPriceSliderTrack();
            List<WebElement> handles = findPriceHandles();
            if (handles.isEmpty()) return false;

            WebElement rightHandle = handles.stream()
                    .filter(WebElement::isDisplayed)
                    .max(Comparator.comparingInt(e -> e.getLocation().x))
                    .orElse(handles.get(handles.size() - 1));

            int containerX = (track != null) ? track.getLocation().x : rightHandle.getLocation().x;
            int width = (track != null) ? track.getSize().width : 220;
            if (width < 40 && track != null) width = track.getRect().width;

            int handleCenterX = rightHandle.getLocation().x + (rightHandle.getSize().width / 2);
            int currentRelX = handleCenterX - containerX;
            int targetRelX = (width * percentFromLeft) / 100;
            int moveX = targetRelX - currentRelX;

            wait.dragByOffset(rightHandle, moveX, 0);
            return true;
        } catch (Exception ignored) {}
        return false;
    }
    private WebElement findPriceSliderTrack() {
        By[] candidates = new By[] {
            By.cssSelector(".rc-slider .rc-slider-track"),
            By.cssSelector(".rc-slider"),
            By.cssSelector(".noUi-target .noUi-base"),
            By.cssSelector(".noUi-target"),
            By.cssSelector("div[class*='range'][class*='slider']")
        };
        for (By by : candidates) {
            try {
                List<WebElement> els = driver.findElements(by);
                for (WebElement el : els) if (el.isDisplayed() && el.getSize().width >= 40) return el;
            } catch (Exception ignored) {}
        }
        return null;
    }
    private List<WebElement> findPriceHandles() {
        SearchContext ctx;
        try { ctx = driver.findElement(priceHeader); } catch (Exception e) { ctx = driver; }
        List<By> sel = Arrays.asList(
                By.cssSelector(".rc-slider .rc-slider-handle"),
                By.cssSelector(".noUi-target .noUi-handle"),
                By.cssSelector("[role='slider']"),
                By.cssSelector("span[class*='handle'], div[class*='handle']")
        );
        List<WebElement> out = new ArrayList<>();
        for (By s : sel) {
            try {
                List<WebElement> f = ctx.findElements(s);
                for (WebElement h : f) if (h.isDisplayed()) out.add(h);
            } catch (Exception ignored) {}
            if (out.size() >= 2) break;
        }
        return out;
    }

    // ---- Strategy 3: click lowest bucket ----
    private boolean clickLowestPriceBucket() {
        List<WebElement> labels = new ArrayList<>();
        try {
            WebElement priceBlock = driver.findElement(priceHeader);
            labels.addAll(priceBlock.findElements(By.xpath(".//label")));
        } catch (Exception e) {
            labels.addAll(driver.findElements(By.xpath("//label")));
        }
        Pattern p = Pattern.compile("(₹|rs\\.?)[\\s]*0\\s*(to|-|–|—)\\s*(₹|rs\\.?)[\\s]*([0-9,]+)", Pattern.CASE_INSENSITIVE);
        int bestUpper = Integer.MAX_VALUE; WebElement best = null;
        for (WebElement lbl : labels) {
            try {
                String t = lbl.getText().replace("\n"," ").trim();
                if (t.isEmpty()) continue;
                Matcher m = p.matcher(t);
                if (m.find()) {
                    int upper = Integer.parseInt(m.group(4).replace(",", ""));
                    if (upper < bestUpper) { bestUpper = upper; best = lbl; }
                }
            } catch (Exception ignored) {}
        }
        if (best != null) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", best);
            try { best.click(); } catch (Exception e) { ((JavascriptExecutor) driver).executeScript("arguments[0].click();", best); }
            UI.pause();
            return true;
        }
        return false;
    }

    // ---- Sort fallback ----
    private void sortByPriceLowToHigh() {
        try {
            wait.scrollIntoView(sortDrop);
            wait.click(sortDrop);
            UI.pause(300);
            if (wait.exists(priceLowToHigh)) {
                wait.click(priceLowToHigh);
            }
        } catch (Exception ignored) {}
    }

    // ===== Cart flow (slow + size select) =====
    private final By firstProductTile = By.cssSelector("li.product-base a[href*='shop'] , li.product-base a[href*='/']");
    private final By addToBagBtn = By.xpath(
        "//button[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'add to bag')]" +
        "|//div[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'add to bag')]"
    );
    private final By goToBagBtn = By.xpath("//*[self::button or self::a][contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'go to bag')]");
    private final By bagIcon = By.xpath("//span[contains(@class,'myntraweb-sprite') and contains(@class,'desktop-iconBag')] | //a[contains(@href,'cart')]");

    // Size options (common Myntra patterns)
    private final By sizeButtons = By.xpath(
        "//*[self::button or self::div or self::span][contains(@class,'size') or contains(.,'Size') or @data-size or @data-reactid]" +
        "[contains(translate(normalize-space(.),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'),'xs') or contains(.,'S') or contains(.,'M') or contains(.,'L') or contains(.,'XL') or contains(.,'2-3') or contains(.,'7-8') or contains(.,'Years')]"
    );

    public void openFirstProduct() {
        waitForGridVisible();
        WebElement first = driver.findElement(firstProductTile);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", first);
        new Actions(driver).keyDown(Keys.CONTROL).click(first).keyUp(Keys.CONTROL).perform(); // open in new tab
        UI.pause(800);

        String current = driver.getWindowHandle();
        for (String h : driver.getWindowHandles()) {
            if (!h.equals(current)) { driver.switchTo().window(h); break; }
        }
        UI.pause(600);
    }

    public void addToBag() {
        // Size select if needed
        chooseAnyAvailableSizeIfRequired();
        wait.scrollIntoView(addToBagBtn);
        UI.pause(400);
        wait.click(addToBagBtn);
        UI.pause(900); // let any animation/size error resolve
    }

    public void goToBag() {
        if (wait.exists(goToBagBtn)) {
            wait.scrollIntoView(goToBagBtn);
            wait.click(goToBagBtn);
        } else {
            wait.scrollIntoView(bagIcon);
            wait.click(bagIcon);
        }
        UI.pause(900);
    }

    private void chooseAnyAvailableSizeIfRequired() {
        // If size boxes present, click first enabled
        List<WebElement> sizes = driver.findElements(sizeButtons);
        for (WebElement s : sizes) {
            try {
                if (s.isDisplayed() && s.isEnabled()) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", s);
                    try { s.click(); } catch (Exception e) { ((JavascriptExecutor) driver).executeScript("arguments[0].click();", s); }
                    UI.pause(500);
                    break;
                }
            } catch (Exception ignored) {}
        }
    }

    // ===== Grid wait helpers =====
    private void waitForGridVisible() {
        try { shortWait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(anyProductCard)); } catch (Exception ignored) {}
        UI.pause(400);
    }
    private void waitForGridRefresh() {
        int initial = driver.findElements(anyProductCard).size();
        long end = System.currentTimeMillis() + 6000;
        while (System.currentTimeMillis() < end) {
            try { shortWait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(anyProductCard)); } catch (Exception ignored) {}
            int now = driver.findElements(anyProductCard).size();
            if (now != initial && now > 0) break;
            UI.pause(250);
        }
        UI.pause(600);
    }

    // ===== shared helpers =====
    private void tryExpand(By header) {
        try {
            if (isPresent(header)) {
                wait.scrollIntoView(header);
                try { wait.click(header); } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
    }
    private boolean clickOneOf(By[] locators) {
        for (By loc : locators) {
            for (int attempt = 1; attempt <= 3; attempt++) {
                try {
                    if (isPresent(loc)) {
                        wait.scrollIntoView(loc);
                        wait.click(loc);
                        return true;
                    }
                } catch (StaleElementReferenceException ignored) {}
                UI.pause(150);
            }
        }
        return false;
    }
    private boolean isPresent(By by) {
        try { driver.findElement(by); return true; } catch (NoSuchElementException e) { return false; }
    }
}
