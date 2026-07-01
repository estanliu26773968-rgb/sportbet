package com.sportbet.common.mq;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class MqIdempotentService {

    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public MqIdempotentService(JdbcTemplate jdbcTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public boolean tryConsume(String messageId, String queueName, String consumerGroup) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO mq_consume_log (id, message_id, queue_name, consumer_group, status, create_time)
                    VALUES (?, ?, ?, ?, 'SUCCESS', ?)
                    """, snowflakeIdGenerator.nextId(), messageId, queueName, consumerGroup, LocalDateTime.now());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void markFailed(String messageId, String queueName, String error) {
        jdbcTemplate.update("""
                UPDATE mq_consume_log SET status = 'FAILED', error_msg = ?, retry_count = retry_count + 1
                WHERE message_id = ? AND queue_name = ?
                """, error != null ? error : "", messageId, queueName);
    }
}
