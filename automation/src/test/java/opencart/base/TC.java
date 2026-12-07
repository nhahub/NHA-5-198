package opencart.base;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Links a test method to the workbook test case(s) it executes, e.g. @TC({"TC_076", "TC_078"}).
 * ResultsListener uses it to write reports/results.json (TC_ID -> Pass/Fail + actual result).
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface TC {
    String[] value();
}
