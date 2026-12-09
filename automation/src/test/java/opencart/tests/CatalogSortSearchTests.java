package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.pages.CatalogPage;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** Req_003: sorting every category, products per page and more search cases (data-driven). */
public class CatalogSortSearchTests extends BaseTest {

    private static final String NO_RESULTS = "There is no product that matches the search criteria.";

    @DataProvider(name = "sorts")
    public static Object[][] sorts() {
        return NewCaseData.SORTS;
    }

    @DataProvider(name = "limits")
    public static Object[][] limits() {
        return NewCaseData.LIMITS;
    }

    @DataProvider(name = "searches")
    public static Object[][] searches() {
        return NewCaseData.SEARCHES;
    }

    @TC({})
    @Test(dataProvider = "sorts", groups = "regression", description = "Sort a category (data-driven)")
    public void sortCategory(String tc, String category, String path, String sort, String order) {
        CatalogPage cat = new CatalogPage(driver);
        cat.openCategory(path + "&sort=" + sort + "&order=" + order + "&limit=100");
        List<String> names = cat.productNames();
        boolean desc = "DESC".equals(order);
        boolean sorted;
        if (sort.equals("p.price")) {
            List<Double> prices = cat.productPrices();
            actual(category + " sorted by price " + order + ": " + prices);
            sorted = isSorted(prices, desc);
            assertEquals(prices.size(), names.size(), "a price for every product");
        } else {
            List<String> lower = new ArrayList<>();
            for (String n : names) lower.add(n.toLowerCase(Locale.ROOT));
            actual(category + " sorted by name " + order + ": " + names);
            sorted = isSorted(lower, desc);
        }
        assertFalse(names.isEmpty(), "the category must list products");
        assertTrue(sorted, "products must be in " + (desc ? "descending" : "ascending") + " order");
    }

    @TC({})
    @Test(dataProvider = "limits", groups = "regression", description = "Products per page (data-driven)")
    public void productsPerPage(String tc, String category, String path, int limit, int expected) {
        CatalogPage cat = new CatalogPage(driver);
        cat.openCategory(path + "&limit=" + limit);
        int shown = cat.productCount();
        actual(category + " with Show = " + limit + ": " + shown + " products on page 1");
        assertEquals(shown, expected);
    }

    @TC({})
    @Test(dataProvider = "searches", groups = "regression", description = "Search (data-driven)")
    public void search(String tc, String keyword, String extra) {
        CatalogPage cat = new CatalogPage(driver);
        cat.openSearch(("search=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8) + extra).split("&"));
        String alert = cat.acceptBrowserAlert(2);              // must stay "" (no script runs)
        List<String> names = cat.productNames();
        String content = cat.contentText();
        String box = String.valueOf(((JavascriptExecutor) driver).executeScript(
                "const e = document.querySelector('#input-search, #search input[name=search]'); return e ? e.value : '';"));
        actual("'" + keyword + "'" + (extra.isEmpty() ? "" : " " + extra) + " -> " + (names.isEmpty() ? "no results" : names));

        switch (keyword.trim() + "|" + extra) {
            case "MAC|": {
                cat.openSearch("search=mac");
                List<String> lower = cat.productNames();
                actual("same search in lower case 'mac' -> " + lower);
                assertFalse(names.isEmpty());
                assertEquals(names, lower, "upper and lower case must give the same results");
                break;
            }
            case "iph|":
            case "iphone|":
                assertTrue(names.contains("iPhone"), "iPhone must be found");
                break;
            case "apple cinema|":
                assertTrue(names.contains("Apple Cinema 30\""), "Apple Cinema 30\" must be found");
                break;
            case "' OR '1'='1|":
                assertTrue(names.isEmpty(), "no products for SQL text");
                assertTrue(content.contains(NO_RESULTS));
                assertFalse(content.toLowerCase(Locale.ROOT).contains("sql"), "no database error shown");
                break;
            case "<script>alert(1)</script>|":
                actual("browser alert: '" + alert + "'; search box shows: " + box);
                assertEquals(alert, "", "no script may run");
                assertEquals(box, keyword, "the text is shown as plain text");
                assertTrue(names.isEmpty());
                break;
            case "mac|&category_id=20&sub_category=true":
                assertTrue(names.contains("iMac"), "iMac (subcategory Mac) must be included");
                break;
            case "|":
                assertTrue(content.contains(NO_RESULTS), "no-results message for an empty search");
                break;
            case "mac|&sort=p.price&order=ASC": {
                List<Double> prices = cat.productPrices();
                actual("prices: " + prices);
                assertFalse(prices.isEmpty());
                assertTrue(isSorted(prices, false), "prices ascending");
                break;
            }
            default:
                throw new IllegalArgumentException("no check defined for " + keyword + extra);
        }
    }

    private static <T extends Comparable<T>> boolean isSorted(List<T> list, boolean desc) {
        List<T> copy = new ArrayList<>(list);
        copy.sort(desc ? Comparator.<T>reverseOrder() : Comparator.<T>naturalOrder());
        return copy.equals(list);
    }

    @SuppressWarnings("unused")
    private static By by(String css) {
        return By.cssSelector(css);
    }
}
