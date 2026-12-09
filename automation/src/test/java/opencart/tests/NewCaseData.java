package opencart.tests;

/** Data rows for the data-driven tests (generated from the workbook test cases TC_117-TC_416). */
final class NewCaseData {
    private NewCaseData() { }

    /** TC_ID, category name, category path, sort, order */
    static final Object[][] SORTS = {
        {"TC_291", "Desktops", "20", "p.price", "ASC"},
        {"TC_292", "Desktops", "20", "p.price", "DESC"},
        {"TC_293", "Desktops", "20", "pd.name", "ASC"},
        {"TC_294", "Desktops", "20", "pd.name", "DESC"},
        {"TC_295", "Laptops & Notebooks", "18", "p.price", "ASC"},
        {"TC_296", "Laptops & Notebooks", "18", "p.price", "DESC"},
        {"TC_297", "Laptops & Notebooks", "18", "pd.name", "ASC"},
        {"TC_298", "Laptops & Notebooks", "18", "pd.name", "DESC"},
        {"TC_299", "Monitors", "25_28", "p.price", "ASC"},
        {"TC_300", "Monitors", "25_28", "p.price", "DESC"},
        {"TC_301", "Monitors", "25_28", "pd.name", "ASC"},
        {"TC_302", "Monitors", "25_28", "pd.name", "DESC"},
        {"TC_303", "Phones & PDAs", "24", "p.price", "ASC"},
        {"TC_304", "Phones & PDAs", "24", "p.price", "DESC"},
        {"TC_305", "Phones & PDAs", "24", "pd.name", "ASC"},
        {"TC_306", "Phones & PDAs", "24", "pd.name", "DESC"},
        {"TC_307", "Cameras", "33", "p.price", "ASC"},
        {"TC_308", "Cameras", "33", "p.price", "DESC"},
        {"TC_309", "Cameras", "33", "pd.name", "ASC"},
        {"TC_310", "Cameras", "33", "pd.name", "DESC"},
        {"TC_311", "MP3 Players", "34", "p.price", "ASC"},
        {"TC_312", "MP3 Players", "34", "p.price", "DESC"},
        {"TC_313", "MP3 Players", "34", "pd.name", "ASC"},
        {"TC_314", "MP3 Players", "34", "pd.name", "DESC"},
    };

    /** TC_ID, category name, category path, limit, expected number of products */
    static final Object[][] LIMITS = {
        {"TC_315", "Desktops", "20", 25, 12},
        {"TC_316", "Desktops", "20", 10, 10},
        {"TC_317", "Laptops & Notebooks", "18", 100, 5},
        {"TC_318", "Phones & PDAs", "24", 25, 3},
    };

    /** TC_ID, keyword, extra URL parameters */
    static final Object[][] SEARCHES = {
        {"TC_319", "MAC", ""},
        {"TC_320", "iph", ""},
        {"TC_321", "apple cinema", ""},
        {"TC_322", " iphone ", ""},
        {"TC_323", "' OR '1'='1", ""},
        {"TC_324", "<script>alert(1)</script>", ""},
        {"TC_325", "mac", "&category_id=20&sub_category=true"},
        {"TC_326", "", ""},
        {"TC_327", "mac", "&sort=p.price&order=ASC"},
    };

    /** TC_ID, account route (logged-out visitor) */
    static final Object[][] LOGIN_REQUIRED = {
        {"TC_376", "account/edit"},
        {"TC_377", "account/password"},
        {"TC_378", "account/address"},
        {"TC_379", "account/address.form"},
        {"TC_380", "account/wishlist"},
        {"TC_381", "account/download"},
        {"TC_382", "account/reward"},
        {"TC_383", "account/transaction"},
        {"TC_384", "account/returns"},
        {"TC_385", "account/newsletter"},
        {"TC_386", "account/affiliate"},
        {"TC_387", "account/tracking"},
        {"TC_388", "account/subscription"},
    };

    /** TC_ID, admin route a limited user must not open */
    static final Object[][] PERMISSIONS = {
        {"TC_389", "catalog/filter"},
        {"TC_390", "catalog/download"},
        {"TC_391", "marketing/affiliate"},
        {"TC_392", "catalog/category"},
        {"TC_393", "catalog/information"},
        {"TC_394", "catalog/manufacturer"},
        {"TC_395", "catalog/review"},
        {"TC_396", "catalog/attribute"},
        {"TC_397", "catalog/option"},
        {"TC_398", "customer/customer"},
        {"TC_399", "customer/customer_group"},
        {"TC_400", "marketing/coupon"},
        {"TC_401", "marketing/marketing"},
        {"TC_402", "user/user"},
        {"TC_403", "user/user_permission"},
        {"TC_404", "setting/setting"},
        {"TC_405", "localisation/currency"},
        {"TC_406", "localisation/country"},
        {"TC_407", "design/layout"},
        {"TC_408", "design/banner"},
        {"TC_409", "sale/returns"},
        {"TC_410", "sale/voucher"},
        {"TC_411", "report/report"},
        {"TC_412", "extension/payment"},
        {"TC_413", "tool/backup"},
    };

    /** TC_ID, account route, text the page must show */
    static final Object[][] ACCOUNT_PAGES = {
        {"TC_371", "account/reward", "Your total number of reward points is: 0"},
        {"TC_372", "account/transaction", "Your current balance is: $0.00"},
        {"TC_373", "account/download", "You have not made any previous downloadable orders!"},
        {"TC_374", "account/returns", "You have not made any previous returns!"},
        {"TC_375", "account/subscription", "No subscriptions found!"},
    };
}
