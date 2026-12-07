-- Switch store e-mails off (OpenCart default) - for manual testing without the mail catcher.
UPDATE oc_setting SET value = '' WHERE `key` = 'config_mail_engine';
