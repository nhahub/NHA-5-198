package opencart.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Category list (product/category) and search results (product/search). */
public class CatalogPage extends BasePage {

    public CatalogPage(WebDriver driver) {
        super(driver);
    }

    public void openHome() {
        openRoute("common/home");
    }

    public void openCategory(String path) {
        openRoute("product/category", "path=" + path);
    }

    public void openSearch(String... params) {
        openRoute("product/search", params);
    }

    /** Opens a top-menu category and clicks one of its links, e.g. ("Desktops", "Mac (1)"). */
    public void menu(String category, String link) {
        WebElement top = visible(By.xpath("//nav[@id='menu']//a[normalize-space()='" + category + "']"));
        new Actions(driver).moveToElement(top).click().perform();
        clickAndWaitForPage(By.xpath("//nav[@id='menu']//a[normalize-space()='" + link + "']"));
    }

    public List<String> productNames() {
        List<String> out = new ArrayList<>();
        for (WebElement e : driver.findElements(By.cssSelector(".product-thumb h4 a"))) out.add(e.getText().trim());
        return out;
    }

    /** Current price of each product in the list (the first amount = special price if any). */
    public List<Double> productPrices() {
        List<Double> out = new ArrayList<>();
        for (WebElement e : driver.findElements(By.cssSelector(".product-thumb .price"))) {
            Matcher m = Pattern.compile("[\\d,]+\\.\\d{2}").matcher(e.getText());
            if (m.find()) out.add(Double.valueOf(m.group().replace(",", "")));
        }
        return out;
    }

    public int productCount() {
        return driver.findElements(By.cssSelector(".product-thumb")).size();
    }

    /** Products in the list that miss an image, a name or a price. */
    public int productsMissingImageNameOrPrice() {
        int missing = 0;
        for (WebElement t : driver.findElements(By.cssSelector(".product-thumb"))) {
            boolean ok = !t.findElements(By.tagName("img")).isEmpty()
                    && !t.findElement(By.cssSelector("h4 a")).getText().trim().isEmpty()
                    && !t.findElements(By.cssSelector(".price")).isEmpty();
            if (!ok) missing++;
        }
        return missing;
    }

    public void showPerPage(String label) {
        String current = new org.openqa.selenium.support.ui.Select(driver.findElement(By.id("input-limit")))
                .getFirstSelectedOption().getText().trim();
        if (current.equals(label)) return;   // already selected: the page does not reload
        WebElement old = driver.findElement(By.tagName("html"));
        selectByText(By.id("input-limit"), label);
        waitStale(old);
    }

    public void sortBy(String label) {
        WebElement old = driver.findElement(By.tagName("html"));
        selectByText(By.id("input-sort"), label);
        waitStale(old);
    }

    public void goToPage(String number) {
        clickAndWaitForPage(By.xpath("//ul[contains(@class,'pagination')]//a[normalize-space()='" + number + "']"));
    }

    public void searchInCategory(String categoryLabel) {
        selectByText(By.id("input-category"), categoryLabel);
        clickAndWaitForPage(By.id("button-search"));
    }

    private void waitStale(WebElement old) {
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.stalenessOf(old));
    }
}
