package opencart.tests;

import opencart.base.BaseTest;
import opencart.base.TC;
import opencart.pages.CatalogPage;
import opencart.utils.Db;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** US_004, US_005 / Req_003 - Browse categories and search products. */
public class CatalogSearchTests extends BaseTest {

    /** Names of the enabled products linked to a category, straight from the database. */
    private static Set<String> namesInCategory(int categoryId) {
        Set<String> names = new HashSet<>();
        for (Map<String, Object> r : Db.query("SELECT pd.name FROM {p}product_to_category pc JOIN {p}product p USING(product_id) "
                + "JOIN {p}product_description pd USING(product_id) WHERE pc.category_id=? AND p.status=1 AND pd.language_id=1", categoryId)) {
            names.add(r.get("name").toString().replace("&quot;", "\"").replace("&amp;", "&"));
        }
        return names;
    }

    @TC({"TC_020"})
    @Test(groups = "regression", description = "List products of a category")
    public void listCategoryProducts() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openHome();
        cat.menu("Laptops & Notebooks", "Show All Laptops & Notebooks");
        List<String> names = cat.productNames();
        actual("Listed " + names.size() + " products: " + String.join(", ", names));
        assertFalse(names.isEmpty());
        assertTrue(namesInCategory(18).containsAll(names));
    }

    @TC({"TC_021"})
    @Test(groups = "regression", description = "List products of a sub-category")
    public void listSubcategoryProducts() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openHome();
        cat.menu("Desktops", "Mac (1)");
        List<String> names = cat.productNames();
        actual("Desktops > Mac lists: " + String.join(", ", names));
        assertFalse(names.isEmpty());
        assertTrue(namesInCategory(27).containsAll(names));
    }

    @TC({"TC_022"})
    @Test(groups = "regression", description = "Product list shows image, name and price")
    public void productListShowsImageNamePrice() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openCategory("20");
        int n = cat.productCount();
        int missing = cat.productsMissingImageNameOrPrice();
        actual(n + " products checked on page 1 of Desktops, products missing image/name/price: " + missing);
        assertTrue(n > 0);
        assertEquals(missing, 0);
    }

    @TC({"TC_023"})
    @Test(groups = "regression", description = "Items per page and pagination keep the category")
    public void limitAndPaginationKeepCategory() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openCategory("20");
        cat.showPerPage("10");
        List<String> p1 = cat.productNames();
        cat.goToPage("2");
        List<String> p2 = cat.productNames();
        Set<String> expected = namesInCategory(20);
        actual("Show 10: page 1 = " + p1.size() + " products, page 2 = " + p2.size() + " products");
        assertEquals(p1.size(), 10);
        assertEquals(p2.size(), expected.size() - 10);
        List<String> all = new ArrayList<>(p1);
        all.addAll(p2);
        assertTrue(expected.containsAll(all));
    }

    @TC({"TC_024"})
    @Test(groups = "regression", description = "Empty category")
    public void emptyCategoryMessage() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openCategory("17");   // Software - no products in the demo data
        boolean shown = cat.contentText().contains("There are no products to list in this category.");
        actual(shown ? "Software category shows: 'There are no products to list in this category.'" : "Message not shown");
        assertTrue(shown);
    }

    @TC({"TC_025"})
    @Test(groups = {"smoke", "regression"}, description = "Search with a valid keyword")
    public void searchValidKeyword() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openHome();
        cat.search("iPhone");
        List<String> names = cat.productNames();
        actual("Results: " + names);
        assertFalse(names.isEmpty());
        assertTrue(names.stream().allMatch(n -> n.toLowerCase().contains("iphone")));
    }

    @TC({"TC_026"})
    @Test(groups = "regression", description = "Search with a keyword that has no match")
    public void searchNoMatch() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openHome();
        cat.search("zzqxw123");
        String msg = "There is no product that matches the search criteria.";
        boolean shown = cat.contentText().contains(msg);
        actual(shown ? "Message shown: '" + msg + "'" : "Message not shown");
        assertTrue(shown);
        assertTrue(cat.productNames().isEmpty());
    }

    @TC({"TC_027"})
    @Test(groups = "regression", description = "Narrow search by category")
    public void searchNarrowByCategory() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openSearch("search=mac");
        List<String> all = cat.productNames();
        cat.searchInCategory("Desktops");
        List<String> filtered = cat.productNames();
        actual("'mac' all categories: " + all + "; Desktops only: " + filtered);
        assertFalse(filtered.isEmpty());
        assertTrue(namesInCategory(20).containsAll(filtered));
        assertTrue(filtered.size() < all.size());
    }

    @TC({"TC_028"})
    @Test(groups = "regression", description = "Search in product descriptions")
    public void searchInDescription() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openSearch("search=Bluetooth");
        List<String> without = cat.productNames();
        cat.openSearch("search=Bluetooth", "description=true");
        List<String> with = cat.productNames();
        actual("'Bluetooth' without description option: " + without.size() + " results; with option: " + with);
        assertTrue(without.isEmpty());
        assertFalse(with.isEmpty());
    }

    @TC({"TC_029"})
    @Test(groups = "regression", description = "Sort search results by price")
    public void sortByPrice() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openSearch("search=mac");
        cat.sortBy("Price (Low > High)");
        List<Double> asc = cat.productPrices();
        cat.sortBy("Price (High > Low)");
        List<Double> desc = cat.productPrices();
        actual("Low>High: " + asc + "; High>Low: " + desc);
        List<Double> sortedAsc = new ArrayList<>(asc);
        sortedAsc.sort(Comparator.naturalOrder());
        List<Double> sortedDesc = new ArrayList<>(desc);
        sortedDesc.sort(Comparator.reverseOrder());
        assertEquals(asc, sortedAsc);
        assertEquals(desc, sortedDesc);
    }

    @TC({"TC_030"})
    @Test(groups = "regression", description = "Sort search results by name")
    public void sortByName() {
        CatalogPage cat = new CatalogPage(driver);
        cat.openSearch("search=mac");
        cat.sortBy("Name (A - Z)");
        List<String> az = cat.productNames();
        cat.sortBy("Name (Z - A)");
        List<String> za = cat.productNames();
        actual("A-Z: " + az + "; Z-A: " + za);
        List<String> sortedAz = new ArrayList<>(az);
        sortedAz.sort(String.CASE_INSENSITIVE_ORDER);
        List<String> sortedZa = new ArrayList<>(za);
        sortedZa.sort(String.CASE_INSENSITIVE_ORDER.reversed());
        assertEquals(az, sortedAz);
        assertEquals(za, sortedZa);
    }
}
