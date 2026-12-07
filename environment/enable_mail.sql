-- Send all store e-mails to the built-in mail catcher (127.0.0.1:1025) used by the Java test suite.
UPDATE oc_setting SET value = 'smtp'                WHERE `key` = 'config_mail_engine';
UPDATE oc_setting SET value = '127.0.0.1'           WHERE `key` = 'config_mail_smtp_hostname';
UPDATE oc_setting SET value = '1025'                WHERE `key` = 'config_mail_smtp_port';
UPDATE oc_setting SET value = 'qa'                  WHERE `key` = 'config_mail_smtp_username';
UPDATE oc_setting SET value = 'qa_pass'             WHERE `key` = 'config_mail_smtp_password';
UPDATE oc_setting SET value = 'store@opencart.test' WHERE `key` = 'config_email';
