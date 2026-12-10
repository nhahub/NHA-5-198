# AI-generated test cases

Generator: **gemini-3.6-flash** - 2026-12-10T13:21:30
These cases were written by an AI model and are **not** part of the executed test suite.


## Req_002 - Customer login, logout and password recovery by email, including temporary blocking after repeated failed attempts.

**AI_R002_01 - Successful customer login with valid credentials**  
Preconditions: Customer account is registered and active in OpenCart storefront. Customer is on the storefront login page (route=account/login).  
Steps: 1. Enter valid email address in the 'E-Mail Address' field.
2. Enter valid password in the 'Password' field.
3. Click the 'Login' button.  
Test data: E-Mail Address: john.doe@example.com, Password: Password123!  
Expected: User is successfully logged in and redirected to the 'My Account' page (route=account/account). 'My Account' header is visible and user session is established.

**AI_R002_02 - Failed customer login with incorrect password**  
Preconditions: Customer account exists in OpenCart storefront. Customer is on the login page (route=account/login).  
Steps: 1. Enter registered email address in the 'E-Mail Address' field.
2. Enter an incorrect password in the 'Password' field.
3. Click the 'Login' button.  
Test data: E-Mail Address: john.doe@example.com, Password: WrongPassword999!  
Expected: Login fails. An alert message 'Warning: No match for E-Mail Address and/or Password.' is displayed at the top of the login page. User remains on the login page.

**AI_R002_03 - Failed customer login with unregistered email address**  
Preconditions: Email address is not registered in the system. Customer is on the login page (route=account/login).  
Steps: 1. Enter unregistered email in the 'E-Mail Address' field.
2. Enter any password in the 'Password' field.
3. Click the 'Login' button.  
Test data: E-Mail Address: nonregistered.user@example.com, Password: Password123!  
Expected: Login fails. An alert message 'Warning: No match for E-Mail Address and/or Password.' is displayed at the top of the login page.

**AI_R002_04 - Temporary account blocking after repeated failed login attempts**  
Preconditions: Customer account exists in OpenCart storefront. Customer is on the login page (route=account/login). Allowed login attempts limit is set to 5.  
Steps: 1. Enter registered email and an incorrect password.
2. Click the 'Login' button.
3. Repeat steps 1-2 for a total of 5 consecutive failed attempts.
4. Enter the same registered email and the correct password, then click the 'Login' button.  
Test data: E-Mail Address: john.doe@example.com, Incorrect Password: InvalidPassword!, Correct Password: Password123!  
Expected: On the 5th failed attempt, an alert warning appears indicating that maximum login attempts have been reached. On step 4, login fails even with correct credentials, displaying: 'Warning: Your account has exceeded allowed number of login attempts. Please try again in 1 hour.'

**AI_R002_05 - Customer logout and session termination**  
Preconditions: Customer is currently logged into the storefront.  
Steps: 1. Click on the 'My Account' dropdown in the header menu.
2. Click the 'Logout' option.
3. Attempt to directly navigate to 'index.php?route=account/account' in the browser address bar.  
Test data: URL: index.php?route=account/account  
Expected: User is redirected to the 'Account Logout' page with confirmation message 'You have been logged off your account.' Attempting step 3 redirects the user back to the login page (route=account/login), confirming the session has ended.

**AI_R002_06 - Password reset request with a registered email address**  
Preconditions: Customer account exists in OpenCart storefront. User is on the 'Forgotten Password' page (route=account/forgotten). Access to email inbox.  
Steps: 1. Enter registered email address in the 'E-Mail Address' field.
2. Click the 'Continue' button.
3. Open customer email inbox and locate the password reset email.  
Test data: E-Mail Address: john.doe@example.com  
Expected: System displays success banner: 'An email with a confirmation link has been sent your email address.' An email is delivered containing a valid password reset URL.

**AI_R002_07 - Password reset request with an unregistered email address**  
Preconditions: Email address does not exist in store database. User is on the 'Forgotten Password' page (route=account/forgotten).  
Steps: 1. Enter unregistered email address in the 'E-Mail Address' field.
2. Click the 'Continue' button.  
Test data: E-Mail Address: unregistered.mail@example.com  
Expected: System displays alert error message: 'Warning: The E-Mail Address was not found in our records, please try again!' No password reset email is generated.

**AI_R002_08 - Set new password via reset link and log in successfully**  
Preconditions: Customer has received a password reset link in email. Customer is NOT logged in.  
Steps: 1. Open the reset link received in the email.
2. Enter new password in 'Password' field.
3. Re-enter new password in 'Password Confirm' field.
4. Click 'Continue' button.
5. Navigate to login page, enter email and new password, and click 'Login'.  
Test data: New Password: NewSecurePassword123!, Password Confirm: NewSecurePassword123!  
Expected: After step 4, user is redirected to login page with success alert: 'Success: Your password has been successfully updated.' After step 5, login succeeds and user is redirected to 'My Account' page.

**AI_R002_09 - Failed login using old password after successful password reset**  
Preconditions: Customer password was successfully reset to 'NewSecurePassword123!'. User is on login page.  
Steps: 1. Enter registered email address in the 'E-Mail Address' field.
2. Enter previous (old) password in the 'Password' field.
3. Click the 'Login' button.  
Test data: E-Mail Address: john.doe@example.com, Old Password: Password123!  
Expected: Login fails. System displays alert error message: 'Warning: No match for E-Mail Address and/or Password.'

**AI_R002_10 - Attempt password reset using an invalid or already used reset link**  
Preconditions: Reset link has already been used to change password once OR token in reset URL is corrupted.  
Steps: 1. Open browser and paste the already used or invalid reset link URL.
2. Press Enter key.  
Test data: Invalid Reset Link: index.php?route=account/forgotten|reset&code=invalid_or_expired_code_123  
Expected: System redirects to the login or forgotten password page with warning message: 'Warning: Password reset link is invalid or was used previously!'


## Req_005 - Shopping cart: add products, change quantities, remove items, empty cart and cart kept after login.

**AI_R005_01 - Verify adding a product updates cart item count, total, and displays a success message**  
Preconditions: OpenCart storefront is accessible. Customer is on the home page or category page. Shopping cart is empty.  
Steps: 1. Search for or navigate to the product page 'MacBook'.
2. Verify product unit price ($602.00) and quantity input default (1).
3. Click the 'Add to Cart' button.
4. Observe the notification banner and top header cart button.  
Test data: Product Name: MacBook, Quantity: 1, Unit Price: $602.00  
Expected: 1. A green success message banner appears: 'Success: You have added MacBook to your shopping cart!'.
2. The header cart button updates to show '1 item(s) - $602.00'.

**AI_R005_02 - Verify adding the same product again increases its quantity in the shopping cart**  
Preconditions: Product 'MacBook' (1 unit, $602.00) is already added to the cart.  
Steps: 1. Navigate to product page for 'MacBook'.
2. Ensure quantity field is set to '1'.
3. Click 'Add to Cart' button again.
4. Open the Shopping Cart page by clicking the header cart button and selecting 'View Cart'.  
Test data: Product Name: MacBook, Additional Quantity: 1  
Expected: 1. Success banner displays upon adding product.
2. On the Shopping Cart page, the quantity for 'MacBook' displays '2'.
3. The line item total displays '$1,204.00' and total cart amount updates to '$1,204.00'.

**AI_R005_03 - Verify an out of stock product cannot be checked out**  
Preconditions: Admin Panel settings disable stock checkout (System > Settings > Option > Stock Checkout = No). Product 'iPhone' is configured with Stock Quantity = 0.  
Steps: 1. Navigate to 'iPhone' product page.
2. Click 'Add to Cart' button.
3. Go to the Shopping Cart page.
4. Observe warning indicators on the cart page.
5. Attempt to click the 'Checkout' button.  
Test data: Product Name: iPhone, Stock: 0, Quantity: 1  
Expected: 1. A red warning banner is displayed: 'Products marked with *** are not available in the desired quantity or not in stock!'.
2. Three asterisks (***) appear next to the 'iPhone' product name.
3. The user is prevented from proceeding to Checkout (Checkout button is disabled or redirects back to Cart with error message).

**AI_R005_04 - Verify changing product quantity in cart updates line total and cart total**  
Preconditions: Shopping cart contains 1 unit of product 'iPhone' ($123.20).  
Steps: 1. Navigate to the Shopping Cart page ('index.php?route=checkout/cart').
2. Locate the quantity field for 'iPhone'.
3. Change the quantity value from '1' to '3'.
4. Click the blue 'Update' (refresh icon) button adjacent to the quantity field.  
Test data: Product Name: iPhone, New Quantity: 3, Unit Price: $123.20  
Expected: 1. A notification banner displays: 'Success: You have modified your shopping cart!'.
2. The line total for 'iPhone' updates to '$369.60'.
3. The cart sub-total and grand total update to '$369.60'.

**AI_R005_05 - Verify removing an item deletes it from cart and recalculates total**  
Preconditions: Shopping cart contains two items: 'MacBook' ($602.00) and 'iPhone' ($123.20). Current cart total is $725.20.  
Steps: 1. Navigate to the Shopping Cart page.
2. Locate the row for 'iPhone'.
3. Click the red 'Remove' (trash icon) button for 'iPhone'.  
Test data: Item to remove: iPhone  
Expected: 1. 'iPhone' item row is removed from the cart table.
2. A notification banner displays: 'Success: You have modified your shopping cart!'.
3. The cart grand total updates to '$602.00'.

**AI_R005_06 - Verify empty cart displays empty message and Checkout button is unavailable**  
Preconditions: Shopping cart contains 1 item ('MacBook').  
Steps: 1. Open the Shopping Cart page.
2. Click the red 'Remove' button next to 'MacBook'.
3. Observe the cart page content and primary buttons.  
Test data: Item to remove: MacBook  
Expected: 1. The cart table is removed.
2. The page content displays message: 'Your shopping cart is empty!'.
3. The 'Checkout' button is not available/present on the page (only a 'Continue' button is displayed).

**AI_R005_07 - Verify cart contents are preserved after customer logs in**  
Preconditions: Customer account exists (Email: 'john.doe@example.com', Password: 'Password123'). Customer is currently NOT logged in (Guest session). Cart is empty.  
Steps: 1. As guest, search for product 'Canon EOS 5D' ($98.00) and click 'Add to Cart'.
2. Click 'My Account' drop-down in top header and select 'Login'.
3. Enter valid customer credentials and click 'Login'.
4. After login, click on the Shopping Cart link or header cart button.  
Test data: Email: john.doe@example.com, Password: Password123, Product: Canon EOS 5D  
Expected: 1. User is successfully logged in.
2. The item 'Canon EOS 5D' with quantity 1 remains present in the shopping cart.
3. Cart total accurately reflects $98.00.


## Req_006 - Coupons in the cart: valid, invalid, expired and used-up coupons, and one coupon at a time.

**AI_R006_01 - Apply a valid percentage discount coupon in the shopping cart**  
Preconditions: 1. Admin panel: A coupon with code 'SAVE10', Type 'Percentage' (10%), Status 'Enabled', valid date range, and unlimited uses exists.
2. Storefront: At least one item (e.g. 'MacBook' priced at $602.00) is added to the shopping cart.  
Steps: 1. Navigate to the Shopping Cart page (index.php?route=checkout/cart).
2. Click on the 'Use Coupon Code' accordion to expand it.
3. Enter 'SAVE10' into the coupon input field.
4. Click the 'Apply Coupon' button.  
Test data: Product: MacBook ($602.00), Coupon Code: SAVE10  
Expected: 1. A success notification alert appears indicating the coupon was applied.
2. In the Order Totals section, a new line item 'Coupon (SAVE10)' is displayed with value '-$60.20'.
3. The Total price is updated to reflect the 10% discount off the Sub-Total.

**AI_R006_02 - Apply a valid fixed amount discount coupon in the shopping cart**  
Preconditions: 1. Admin panel: A coupon with code 'FIXED15', Type 'Fixed Amount' ($15.00), Status 'Enabled', valid date range exists.
2. Storefront: An item (e.g. 'iPhone' priced at $123.20) is in the shopping cart.  
Steps: 1. Navigate to the Shopping Cart page.
2. Expand the 'Use Coupon Code' section.
3. Enter 'FIXED15' in the coupon input field.
4. Click the 'Apply Coupon' button.  
Test data: Product: iPhone ($123.20), Coupon Code: FIXED15  
Expected: 1. A success alert is displayed.
2. A line item 'Coupon (FIXED15)' appears in the totals section with value '-$15.00'.
3. The Total price is reduced by exactly $15.00.

**AI_R006_03 - Attempt to apply a non-existent invalid coupon code**  
Preconditions: 1. Storefront: Product 'MacBook' is added to the shopping cart.  
Steps: 1. Navigate to the Shopping Cart page.
2. Expand 'Use Coupon Code'.
3. Enter 'INVALID999' into the coupon input field.
4. Click the 'Apply Coupon' button.  
Test data: Coupon Code: INVALID999  
Expected: 1. An error message 'Warning: Coupon is either invalid, expired or reached its usage limit!' is displayed.
2. No coupon discount line item is added to the cart totals.
3. Cart total remains unchanged.

**AI_R006_04 - Attempt to apply an expired coupon code**  
Preconditions: 1. Admin panel: A coupon 'EXPIRED10' exists with Date End set to a past date (e.g. 2020-01-01) and Status 'Enabled'.
2. Storefront: Item in shopping cart.  
Steps: 1. Navigate to the Shopping Cart page.
2. Expand 'Use Coupon Code'.
3. Enter 'EXPIRED10' into the coupon input field.
4. Click 'Apply Coupon'.  
Test data: Coupon Code: EXPIRED10 (Date End: 2020-01-01)  
Expected: 1. An error message 'Warning: Coupon is either invalid, expired or reached its usage limit!' is displayed.
2. No discount is applied to cart totals.

**AI_R006_05 - Attempt to apply a coupon whose start date is in the future**  
Preconditions: 1. Admin panel: A coupon 'FUTURE20' exists with Date Start set to a future date (e.g. 2099-01-01) and Status 'Enabled'.
2. Storefront: Item in shopping cart.  
Steps: 1. Open Shopping Cart page.
2. Expand 'Use Coupon Code'.
3. Enter 'FUTURE20' into the coupon field.
4. Click 'Apply Coupon'.  
Test data: Coupon Code: FUTURE20 (Date Start: 2099-01-01)  
Expected: 1. An error message 'Warning: Coupon is either invalid, expired or reached its usage limit!' is displayed.
2. No discount is applied to cart totals.

**AI_R006_06 - Attempt to apply a coupon code that has reached its usage limit**  
Preconditions: 1. Admin panel: A coupon 'MAXUSED' has 'Uses Per Coupon' set to 1, and 1 order has already used this coupon.
2. Storefront: User adds an item to cart.  
Steps: 1. Navigate to the Shopping Cart page.
2. Expand 'Use Coupon Code'.
3. Enter 'MAXUSED' in the input field.
4. Click 'Apply Coupon'.  
Test data: Coupon Code: MAXUSED (Uses Per Coupon: 1, Total Uses count: 1)  
Expected: 1. An error message 'Warning: Coupon is either invalid, expired or reached its usage limit!' is displayed.
2. No coupon discount line item is added to the totals.

**AI_R006_07 - Apply a second valid coupon to replace an already applied coupon**  
Preconditions: 1. Coupons 'SAVE10' (10%) and 'FIXED15' ($15.00) are enabled in Admin.
2. Storefront: Cart contains 'MacBook' ($602.00) and coupon 'SAVE10' is currently applied (Line 'Coupon (SAVE10)' shows -$60.20).  
Steps: 1. On the Shopping Cart page, expand 'Use Coupon Code'.
2. Clear the field and enter the second coupon code 'FIXED15'.
3. Click 'Apply Coupon'.  
Test data: Initial Coupon: SAVE10, Replacement Coupon: FIXED15  
Expected: 1. A success message appears indicating the new coupon has been applied.
2. The line 'Coupon (SAVE10)' is removed.
3. A single new line item 'Coupon (FIXED15)' is displayed with value '-$15.00'.
4. Only one coupon discount is applied to the Total at a time.


## Req_007 - Checkout (guest and registered customer) and order confirmation, including summary, email and cart reset.

**AI_R007_01 - Guest Checkout - Complete order flow with mandatory fields, Flat Rate, Cash On Delivery, and T&C**  
Preconditions: 1. OpenCart storefront accessible.
2. Admin setting 'Checkout Terms' is enabled.
3. Mail configuration is active in environment.
4. Shipping method 'Flat Rate' ($5.00) and Payment method 'Cash On Delivery' enabled.  
Steps: 1. Navigate to storefront and add 'MacBook' (Qty: 1) to cart.
2. Click Checkout.
3. Choose 'Guest Checkout' option.
4. Enter mandatory fields: First Name, Last Name, E-Mail, Address 1, City, Postcode, Country, Region.
5. Select Shipping Method 'Flat Rate - $5.00'.
6. Select Payment Method 'Cash On Delivery'.
7. Check 'I have read and agree to the Terms & Conditions'.
8. Click 'Confirm Order'.  
Test data: First Name: John, Last Name: Doe, E-Mail: john.guest@example.com, Address 1: 123 Main St, City: New York, Postcode: 10001, Country: United States, Region: New York, Product: MacBook ($602.00)  
Expected: 1. Order completes and user is redirected to page titled 'Your order has been placed!'.
2. Cart header shows 0 items.
3. Confirmation e-mail is sent to john.guest@example.com containing order number, product details, quantities, and total cost.

**AI_R007_02 - Registered Customer Checkout - Select saved address and verify Order History status**  
Preconditions: 1. Customer account registered with a saved address.
2. Customer is logged in to storefront.
3. Product added to cart.  
Steps: 1. Navigate to Checkout.
2. Select 'I want to use an existing address' for shipping.
3. Select Shipping Method 'Flat Rate - $5.00' and Payment Method 'Cash On Delivery'.
4. Accept Terms & Conditions and click 'Confirm Order'.
5. On 'Your order has been placed!' page, click the 'history' link.
6. Verify the newly created order entry in Order History.  
Test data: User: registered_user@example.com / Password123, Product: iPhone ($123.20)  
Expected: 1. Saved address is auto-selected without requiring manual address typing.
2. Success page displays order completion text with a direct link to 'order history'.
3. Order History page displays the newly placed order once with status 'Pending'.
4. Shopping cart is cleared.

**AI_R007_03 - Guest Checkout - Validation errors on missing required fields**  
Preconditions: 1. Product added to cart.
2. On Checkout page as Guest.  
Steps: 1. Proceed to Guest Checkout form.
2. Leave First Name, Last Name, E-Mail, Address 1, City, Postcode, Country, and Region completely blank.
3. Click 'Continue' to attempt moving to next step.  
Test data: All required address/contact input fields set to empty  
Expected: 1. Validation error messages appear directly below each missing required field (e.g., 'First Name must be between 1 and 32 characters!').
2. Checkout process does not continue.

**AI_R007_04 - Guest Checkout - Validation error for invalid email address format**  
Preconditions: 1. Product added to cart.
2. On Guest Checkout page.  
Steps: 1. Fill valid data for First Name, Last Name, Address 1, City, Postcode, Country, Region.
2. Enter invalid email string into E-Mail field.
3. Click 'Continue'.  
Test data: E-Mail: invalid-email-format@, First Name: John, Last Name: Doe, Address 1: 123 Main St, City: NY, Postcode: 10001, Country: United States, Region: New York  
Expected: 1. Error message 'E-Mail Address does not appear to be valid!' is displayed directly under the E-Mail field.
2. Checkout does not proceed.

**AI_R007_05 - Checkout - Prevent completion when Terms & Conditions are not agreed**  
Preconditions: 1. Store setting 'Checkout Terms' is configured to an active terms article in Admin.
2. Valid checkout details filled in.  
Steps: 1. Proceed to final step of Checkout.
2. Select Flat Rate shipping and Cash On Delivery payment.
3. Ensure the 'Terms & Conditions' checkbox is unchecked.
4. Click 'Confirm Order' button.  
Test data: Terms & Conditions checkbox: Unchecked  
Expected: 1. Warning notification 'Warning: You must agree to the Terms & Conditions!' appears.
2. Order is not placed and user remains on checkout step.

**AI_R007_06 - Checkout Order Summary - Verification of Sub-Total, Shipping, Tax, and Total calculation**  
Preconditions: 1. Storefront accessible.
2. Product with fixed price added to cart.  
Steps: 1. Add 2 units of 'Canon EOS 5D' ($100.00 each) to cart.
2. Proceed to Checkout and reach the Order Summary step.
3. Select Shipping Method 'Flat Rate - $5.00'.
4. Calculate sum of Sub-Total + Shipping + Taxes and compare with Total row.  
Test data: Product Price: $100.00, Quantity: 2, Flat Rate Shipping: $5.00, Tax Rate: $0.00  
Expected: 1. Summary displays:
   - Sub-Total: $200.00
   - Flat Shipping Rate: $5.00
   - Total: $205.00
2. Total value is equal to the exact sum of Sub-Total, Shipping, and Taxes.

**AI_R007_07 - Guest Order Confirmation - Verification of cart reset and absence of order history**  
Preconditions: 1. Guest customer completes order successfully.  
Steps: 1. Observe confirmation screen after placing a guest order.
2. Check for presence of 'order history' link on success page.
3. Click on Header Shopping Cart icon or visit '/index.php?route=checkout/cart'.
4. Attempt to access '/index.php?route=account/order' as Guest.  
Test data: Completed Guest Order  
Expected: 1. 'Your order has been placed!' page is shown without any account order history link.
2. Shopping cart is empty ('Your shopping cart is empty!').
3. Guest user accessing order history route is redirected to Login page or denied access.


## Req_008 - Order history and order details visible only to the owner of the orders.

**AI_R008_01 - Verify Order History lists only the logged-in customer's own orders with mandatory columns**  
Preconditions: OpenCart storefront is accessible. Customer 'John Doe' (john.doe@example.com) has placed Order #101. Customer 'Jane Smith' has placed Order #102.  
Steps: 1. Navigate to the storefront URL.
2. Log in with customer credentials 'john.doe@example.com'.
3. Click on 'My Account' dropdown in the top header and select 'Order History'.
4. Inspect the listed orders and column headers in the table.  
Test data: Email: 'john.doe@example.com', Password: 'Password123'  
Expected: Only Order #101 belonging to John Doe is listed in the history. Order #102 belonging to Jane Smith is not visible. Table displays columns: Order ID, Customer, No. of Products, Status, Total, and Date Added.

**AI_R008_02 - Verify Order Details page displays comprehensive order details and history**  
Preconditions: Customer 'John Doe' is logged in and has an existing order (Order #101).  
Steps: 1. Go to 'Order History' page (route=account/order).
2. Locate Order #101 and click the 'View' (eye icon) button in the Action column.
3. Verify all displayed sections on the Order Information page.  
Test data: Order ID: 101  
Expected: Order details page displays: list of products, quantities, individual unit prices, total prices, shipping address, payment method, shipping method, and order status history section.

**AI_R008_03 - Security - Verify unauthorized access to another customer's order details via URL manipulation fails**  
Preconditions: Customer 'John Doe' is logged in. Order #102 exists in the database but belongs to Customer 'Jane Smith'.  
Steps: 1. Log in as Customer 'John Doe'.
2. Manually enter the URL in browser address bar: index.php?route=account/order/info&order_id=102
3. Press Enter to request the page.  
Test data: Target URL: index.php?route=account/order/info&order_id=102  
Expected: Page displays error text 'Order could not be found!'. No order data, address, products, or sensitive customer details for Order #102 are shown.

**AI_R008_04 - Security - Verify non-logged in guest user accessing order history or details is redirected to login**  
Preconditions: User is currently a non-logged in visitor (guest session).  
Steps: 1. Open a browser session without logging in.
2. Directly enter URL for Order History: index.php?route=account/order and press Enter.
3. Verify page response.
4. Directly enter URL for specific Order Details: index.php?route=account/order/info&order_id=101 and press Enter.
5. Verify page response.  
Test data: URLs: 'index.php?route=account/order', 'index.php?route=account/order/info&order_id=101'  
Expected: For both URLs, user is automatically redirected to the Account Login page (route=account/login). No order history or order details are accessible.

**AI_R008_05 - Verify empty state message for a logged-in customer with zero orders**  
Preconditions: Customer 'New User' (newuser@example.com) is registered and has never placed an order.  
Steps: 1. Navigate to Storefront login page.
2. Log in using credentials for 'newuser@example.com'.
3. Navigate to 'Order History' page via My Account menu.  
Test data: Email: 'newuser@example.com', Password: 'Password123'  
Expected: No orders are listed in the table. The page displays the text message 'You have not made any previous orders!'.
