-- SportBet 彩票模块测试种子数据
USE sportbet;

INSERT INTO lottery_issue (id, issue_no, lottery_type, sale_start, sale_end, draw_time, status)
VALUES (80001, '2026001', 'SSQ', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), NULL, 0)
ON DUPLICATE KEY UPDATE
    sale_start = DATE_SUB(NOW(), INTERVAL 1 DAY),
    sale_end = DATE_ADD(NOW(), INTERVAL 2 DAY),
    draw_time = NULL,
    draw_numbers = NULL,
    status = 0;
