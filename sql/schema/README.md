# Schema Scripts

Canonical DDL is maintained in:

- `deploy/mysql/init/01-init-db.sql` — users, wallet, payment
- `deploy/mysql/init/02-init-business.sql` — crypto, sportsbook, casino, slot, lottery, agent, activity, system

Module mapping:

| Script section | Module |
|----------------|--------|
| users | user |
| wallet_* | wallet |
| payment_* | payment |
| usdt_*, blockchain_tx | crypto |
| match_info, odds_info, bet_* | sportsbook |
| casino_* | casino |
| slot_*, jackpot_* | slot |
| lottery_* | lottery |
| agent, commission_* | agent |
| activity_* | activity |
| operation_log | admin |
