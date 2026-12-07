# Test environment setup (Windows + XAMPP)

| Item | Value |
|---|---|
| Application | OpenCart **4.0.2.3** with demo data (<https://github.com/opencart/opencart/releases/tag/4.0.2.3>) |
| Server | XAMPP: Apache + PHP 8.x + MySQL/MariaDB |
| Store URL | `http://localhost/opencart/` |
| Admin | `http://localhost/opencart/admin/` - user `admin` / password `Admin@123` (test only) |
| Database | `opencart`, user `root`, no password, prefix `oc_` |
| Mail | SMTP to `127.0.0.1:1025` - caught by the Java suite's built-in MailCatcher |
| Tools | IntelliJ IDEA, JDK 17+, Maven (bundled), Chrome, Postman |

## Install (about 30 minutes)

1. Install **XAMPP** (PHP 8.x). Start **Apache** and **MySQL** in the XAMPP Control Panel.
2. In `C:\xampp\php\php.ini` remove the `;` in front of `extension=gd` and `extension=zip`, save, restart Apache.
3. Download OpenCart 4.0.2.3, copy its **`upload`** folder to `C:\xampp\htdocs` and rename it to **`opencart`**.
4. Rename `config-dist.php` → `config.php` in `opencart\` and in `opencart\admin\`.
5. phpMyAdmin (`http://localhost/phpmyadmin`) → **New** → database `opencart`, collation `utf8mb4_general_ci`.
6. Open `http://localhost/opencart/` → installer: DB `localhost` / `root` / (empty) / `opencart` / port `3306` / prefix `oc_`;
   admin `admin` / `Admin@123` / `admin@example.com`. Delete the `install` folder afterwards.
7. phpMyAdmin → database `opencart` → **SQL** tab → run [`test_data.sql`](test_data.sql), then [`enable_mail.sql`](enable_mail.sql).

| File | What it changes |
|---|---|
| `test_data.sql` | API key `DEPI-OCART-QA-API-KEY-2026` + allowed IPs `127.0.0.1`, `::1`; Checkout Terms = Terms & Conditions; 7 test coupons |
| `enable_mail.sql` | Store e-mails go to `127.0.0.1:1025` (the Java suite starts a mail catcher there) |
| `disable_mail.sql` | Switch e-mails off again (OpenCart default) for manual testing without the catcher |

## Check the environment

The small Maven project **opencart-setup-check** (or any test in `automation/`) confirms Java, Selenium, Chrome,
OpenCart and MySQL are reachable.

## Reset before a new cycle

Drop the `opencart` database, create it again, rerun the installer (put the `install` folder back) and load the two SQL files.
This gives the same clean baseline every cycle (Test Plan 5.6, configuration management).
