-- Ensure app/Navicat can connect via TCP (127.0.0.1 / localhost), not only '%'.
CREATE USER IF NOT EXISTS 'sportbet'@'localhost' IDENTIFIED WITH mysql_native_password BY 'sportbet123';
CREATE USER IF NOT EXISTS 'sportbet'@'127.0.0.1' IDENTIFIED WITH mysql_native_password BY 'sportbet123';
GRANT ALL PRIVILEGES ON sportbet.* TO 'sportbet'@'localhost';
GRANT ALL PRIVILEGES ON sportbet.* TO 'sportbet'@'127.0.0.1';
FLUSH PRIVILEGES;
