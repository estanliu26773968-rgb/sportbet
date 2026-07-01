package com.sportbet.agent.mq;

public final class AgentMqConstants {

    private AgentMqConstants() {
    }

    public static final String EXCHANGE_AGENT = "sportbet.agent";

    public static final String QUEUE_AGENT_COMMISSION = "agent.commission";
    public static final String QUEUE_AGENT_REPORT = "agent.report";
    public static final String QUEUE_AGENT_COMPENSATE = "agent.compensate";

    public static final String ROUTING_COMMISSION = "agent.commission";
    public static final String ROUTING_REPORT = "agent.report";
    public static final String ROUTING_COMPENSATE = "agent.compensate";
}
