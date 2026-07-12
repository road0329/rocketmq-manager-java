package com.rocketmq.manager.service;

import org.apache.rocketmq.client.consumer.DefaultMQPullConsumer;
import org.apache.rocketmq.client.consumer.PullResult;
import org.apache.rocketmq.client.consumer.PullStatus;
import org.apache.rocketmq.common.admin.ConsumeStats;
import org.apache.rocketmq.common.admin.OffsetWrapper;
import org.apache.rocketmq.common.admin.TopicStatsTable;
import org.apache.rocketmq.common.admin.TopicOffset;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.common.message.MessageQueue;
import org.apache.rocketmq.common.protocol.body.ClusterInfo;
import org.apache.rocketmq.common.protocol.body.ConsumerConnection;
import org.apache.rocketmq.common.protocol.body.GroupList;
import org.apache.rocketmq.common.protocol.body.KVTable;
import org.apache.rocketmq.common.protocol.body.TopicList;
import org.apache.rocketmq.common.protocol.route.TopicRouteData;
import org.apache.rocketmq.common.protocol.route.BrokerData;
import org.apache.rocketmq.common.protocol.route.QueueData;
import org.apache.rocketmq.common.protocol.route.TopicRouteData;
import org.apache.rocketmq.tools.admin.DefaultMQAdminExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.rocketmq.manager.model.ConnectionConfig;

import java.util.*;

public class RocketMQService {
    private static final Logger log = LoggerFactory.getLogger(RocketMQService.class);
    private DefaultMQAdminExt admin;
    private DefaultMQPullConsumer pullConsumer;
    private ConnectionConfig connConfig;

    // ─── 连接 ─────────────────────────────────

    public void connect(ConnectionConfig config) throws Exception {
        log.info("连接 RocketMQ NameServer: {}", config.getNameServer());
        admin = new DefaultMQAdminExt();
        admin.setNamesrvAddr(config.getNameServer());
        admin.start();

        pullConsumer = new DefaultMQPullConsumer("rocketmq_manager_pull_" + System.currentTimeMillis());
        pullConsumer.setNamesrvAddr(config.getNameServer());
        pullConsumer.setConsumerPullTimeoutMillis(5000);
        pullConsumer.start();

        connConfig = config;
        log.info("RocketMQ 连接成功");
    }

    public void disconnect() {
        try { if (admin != null) admin.shutdown(); } catch (Exception e) { log.warn("关闭 admin 失败: {}", e.getMessage()); }
        try { if (pullConsumer != null) pullConsumer.shutdown(); } catch (Exception e) { log.warn("关闭 pullConsumer 失败: {}", e.getMessage()); }
        admin = null; pullConsumer = null;
    }

    public boolean isConnected() { return admin != null; }

    // ─── 集群 ─────────────────────────────────

    public Map<String, Object> getClusterInfo() throws Exception {
        log.debug("获取集群信息");
        ClusterInfo cluster = admin.examineBrokerClusterInfo();
        TopicList topics = admin.fetchAllTopicList();

        String clusterName = "DefaultCluster";
        if (cluster.getClusterAddrTable() != null && !cluster.getClusterAddrTable().isEmpty()) {
            clusterName = cluster.getClusterAddrTable().keySet().iterator().next();
        }

        Map<String, Object> info = new LinkedHashMap<>();
        info.put("clusterName", clusterName);
        info.put("brokerCount", cluster.getBrokerAddrTable() != null ? cluster.getBrokerAddrTable().size() : 0);
        info.put("topicCount", topics.getTopicList() != null ? topics.getTopicList().size() : 0);
        info.put("status", "active");
        log.info("集群: {} 个 Broker, {} 个 Topic", info.get("brokerCount"), info.get("topicCount"));
        return info;
    }

    // ─── Broker ───────────────────────────────

    /** 只返回基本信息，不调用 runtime API（快） */
    public List<Map<String, Object>> getBrokers() throws Exception {
        log.debug("获取 Broker 列表");
        ClusterInfo cluster = admin.examineBrokerClusterInfo();
        List<Map<String, Object>> result = new ArrayList<>();

        String clusterName = "DefaultCluster";
        if (cluster.getClusterAddrTable() != null && !cluster.getClusterAddrTable().isEmpty()) {
            clusterName = cluster.getClusterAddrTable().keySet().iterator().next();
        }

        if (cluster.getBrokerAddrTable() != null) {
            for (Map.Entry<String, BrokerData> entry : cluster.getBrokerAddrTable().entrySet()) {
                String brokerName = entry.getKey();
                BrokerData brokerData = entry.getValue();
                if (brokerData.getBrokerAddrs() != null) {
                    for (Map.Entry<Long, String> addrEntry : brokerData.getBrokerAddrs().entrySet()) {
                        Map<String, Object> b = new LinkedHashMap<>();
                        b.put("name", brokerName);
                        b.put("clusterName", clusterName);
                        b.put("brokerAddr", addrEntry.getValue());
                        b.put("brokerId", addrEntry.getKey());
                        b.put("brokerRole", addrEntry.getKey() == 0 ? "MASTER" : "SLAVE");
                        result.add(b);
                    }
                }
            }
        }
        log.info("获取到 {} 个 Broker", result.size());
        return result;
    }

    /** 运行时指标（慢，按需调用） */
    public Map<String, Object> getBrokerRuntimeInfo(String brokerAddr) throws Exception {
        log.debug("获取 Broker 运行时信息: {}", brokerAddr);
        KVTable rt = admin.fetchBrokerRuntimeStats(brokerAddr);
        Map<String, Object> result = new LinkedHashMap<>();
        if (rt != null && rt.getTable() != null) {
            for (Map.Entry<String, String> e : rt.getTable().entrySet()) {
                result.put(e.getKey(), e.getValue());
            }
        }
        log.info("Broker {} 运行时指标: {} 项", brokerAddr, result.size());
        return result;
    }

    /** Broker 配置列表 */
    public List<Map<String, Object>> getBrokerConfig(String brokerAddr) throws Exception {
        log.debug("获取 Broker 配置: {}", brokerAddr);
        Map<String, Object> rt = getBrokerRuntimeInfo(brokerAddr);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Object> e : rt.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", e.getKey());
            row.put("value", e.getValue());
            result.add(row);
        }
        return result;
    }

    // ─── Topic ────────────────────────────────

    public List<String> getTopics() throws Exception {
        log.debug("获取 Topic 列表");
        TopicList list = admin.fetchAllTopicList();
        List<String> result = new ArrayList<>(list.getTopicList());
        Collections.sort(result);
        log.info("获取到 {} 个 Topic", result.size());
        return result;
    }

    public List<Map<String, Object>> getTopicStats(String topic) throws Exception {
        log.debug("获取 Topic 统计: {}", topic);
        TopicStatsTable stats = admin.examineTopicStats(topic);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<MessageQueue, TopicOffset> entry : stats.getOffsetTable().entrySet()) {
            MessageQueue mq = entry.getKey();
            TopicOffset offset = entry.getValue();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("broker", mq.getBrokerName());
            row.put("queueId", mq.getQueueId());
            row.put("minOffset", offset.getMinOffset());
            row.put("maxOffset", offset.getMaxOffset());
            row.put("lastUpdate", offset.getLastUpdateTimestamp());
            result.add(row);
        }
        log.info("Topic {} 统计: {} 条队列", topic, result.size());
        return result;
    }

    public List<Map<String, Object>> getTopicRouteInfo(String topic) throws Exception {
        log.debug("获取 Topic 路由: {}", topic);
        TopicRouteData route = admin.examineTopicRouteInfo(topic);
        List<Map<String, Object>> result = new ArrayList<>();
        if (route != null && route.getQueueDatas() != null) {
            for (QueueData q : route.getQueueDatas()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("brokerName", q.getBrokerName());
                row.put("readQueueNums", q.getReadQueueNums());
                row.put("writeQueueNums", q.getWriteQueueNums());
                row.put("perm", q.getPerm());
                row.put("topicSysFlag", q.getTopicSysFlag());
                result.add(row);
            }
        }
        log.info("Topic {} 路由: {} 条", topic, result.size());
        return result;
    }

    public List<Map<String, Object>> getTopicConfig(String topic) throws Exception {
        log.debug("获取 Topic 配置: {}", topic);
        // 复用 stats 数据展示
        return getTopicStats(topic);
    }

    public List<Map<String, Object>> getTopicConsumeStats(String topic) throws Exception {
        log.debug("获取 Topic 消费统计: {}", topic);
        GroupList gl = admin.queryTopicConsumeByWho(topic);
        List<Map<String, Object>> result = new ArrayList<>();
        if (gl != null && gl.getGroupList() != null) {
            for (String group : gl.getGroupList()) {
                try {
                    ConsumeStats stats = admin.examineConsumeStats(group, topic);
                    if (stats != null && stats.getOffsetTable() != null) {
                        for (Map.Entry<MessageQueue, OffsetWrapper> entry : stats.getOffsetTable().entrySet()) {
                            MessageQueue mq = entry.getKey();
                            OffsetWrapper ow = entry.getValue();
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("group", group);
                            row.put("broker", mq.getBrokerName());
                            row.put("queueId", mq.getQueueId());
                            row.put("consumeOffset", ow.getConsumerOffset());
                            row.put("brokerOffset", ow.getBrokerOffset());
                            row.put("diff", ow.getBrokerOffset() - ow.getConsumerOffset());
                            result.add(row);
                        }
                    }
                } catch (Exception e) {
                    log.warn("消费组 {} 统计失败: {}", group, e.getMessage());
                }
            }
        }
        log.info("Topic {} 消费统计: {} 条", topic, result.size());
        return result;
    }

    // ─── Consumer ─────────────────────────────

    public List<Map<String, Object>> getConsumerGroups() throws Exception {
        log.debug("获取消费组列表");
        Set<String> groups = new TreeSet<>();

        // 方法1: 通过 Topic 消费关系获取
        try {
            TopicList topics = admin.fetchAllTopicList();
            for (String topic : topics.getTopicList()) {
                try {
                    GroupList gl = admin.queryTopicConsumeByWho(topic);
                    if (gl != null && gl.getGroupList() != null) {
                        groups.addAll(gl.getGroupList());
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            log.warn("通过 Topic 获取消费组失败: {}", e.getMessage());
        }

        // 方法2: 通过 RETRY topic 获取消费组名
        try {
            TopicList topics = admin.fetchAllTopicList();
            for (String topic : topics.getTopicList()) {
                if (topic.startsWith("%RETRY%")) {
                    String group = topic.substring(7); // 去掉 "%RETRY%" 前缀
                    groups.add(group);
                }
            }
        } catch (Exception e) {
            log.warn("通过 RETRY topic 获取消费组失败: {}", e.getMessage());
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (String group : groups) {
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("group", group);
            try {
                ConsumeStats stats = admin.examineConsumeStats(group);
                g.put("consumeTps", stats.getConsumeTps());
                g.put("diffTotal", stats.computeTotalDiff());
            } catch (Exception e) {
                g.put("consumeTps", 0.0);
                g.put("diffTotal", 0L);
            }
            result.add(g);
        }
        log.info("获取到 {} 个消费组", result.size());
        return result;
    }

    public List<Map<String, Object>> getConsumerClients(String group) throws Exception {
        log.debug("获取消费组客户端: {}", group);
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            ConsumerConnection conn = admin.examineConsumerConnectionInfo(group);
            if (conn != null && conn.getConnectionSet() != null) {
                for (org.apache.rocketmq.common.protocol.body.Connection c : conn.getConnectionSet()) {
                    Map<String, Object> client = new LinkedHashMap<>();
                    client.put("clientId", c.getClientId());
                    client.put("clientAddr", c.getClientAddr());
                    client.put("language", c.getLanguage());
                    client.put("version", c.getVersion());
                    result.add(client);
                }
            }
        } catch (Exception e) {
            log.warn("获取消费组 {} 客户端失败: {}", group, e.getMessage());
        }
        log.info("消费组 {} 客户端: {} 个", group, result.size());
        return result;
    }

    // ─── 消息 ─────────────────────────────────

    /** 用 PullConsumer 拉取消息 */
    public List<Map<String, Object>> pullMessages(String topic, int maxNum) throws Exception {
        log.debug("拉取消息: topic={}, max={}", topic, maxNum);
        List<Map<String, Object>> result = new ArrayList<>();
        if (pullConsumer == null) {
            log.warn("PullConsumer 未初始化");
            return result;
        }

        Set<MessageQueue> mqs = pullConsumer.fetchSubscribeMessageQueues(topic);
        log.debug("Topic {} 有 {} 个队列", topic, mqs.size());

        for (MessageQueue mq : mqs) {
            if (result.size() >= maxNum) break;
            long minOffset = pullConsumer.minOffset(mq);
            int remain = maxNum - result.size();
            try {
                PullResult pr = pullConsumer.pull(mq, "*", minOffset, Math.min(remain, 32));
                if (pr.getPullStatus() == PullStatus.FOUND && pr.getMsgFoundList() != null) {
                    for (MessageExt msg : pr.getMsgFoundList()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("msgId", msg.getMsgId());
                        row.put("queueId", msg.getQueueId());
                        row.put("queueOffset", msg.getQueueOffset());
                        row.put("tags", msg.getTags() != null ? msg.getTags() : "");
                        row.put("keys", msg.getKeys() != null ? msg.getKeys() : "");
                        byte[] body = msg.getBody();
                        row.put("bodySize", body != null ? body.length : 0);
                        row.put("body", body != null ? new String(body, "UTF-8") : "");
                        row.put("bornTimestamp", msg.getBornTimestamp());
                        row.put("storeTimestamp", msg.getStoreTimestamp());
                        row.put("brokerName", mq.getBrokerName());
                        result.add(row);
                        if (result.size() >= maxNum) break;
                    }
                }
            } catch (Exception e) {
                log.warn("拉取队列 {} 失败: {}", mq, e.getMessage());
            }
        }
        log.info("拉取到 {} 条消息", result.size());
        return result;
    }

    /** 按 msgId 查看消息 */
    public Map<String, Object> viewMessage(String topic, String msgId) throws Exception {
        log.debug("查看消息: topic={}, msgId={}", topic, msgId);
        MessageExt msg = admin.viewMessage(topic, msgId);
        Map<String, Object> row = new LinkedHashMap<>();
        if (msg != null) {
            row.put("msgId", msg.getMsgId());
            row.put("queueId", msg.getQueueId());
            row.put("queueOffset", msg.getQueueOffset());
            row.put("tags", msg.getTags());
            row.put("keys", msg.getKeys());
            row.put("body", new String(msg.getBody(), "UTF-8"));
            row.put("bornTimestamp", msg.getBornTimestamp());
            row.put("storeTimestamp", msg.getStoreTimestamp());
        }
        return row;
    }

    public Map<String, Object> sendMessage(String brokerAddr, String producerGroup,
            String topic, String tag, String keys, String body) throws Exception {
        log.info("发送消息: topic={}, tag={}, keys={}", topic, tag, keys);
        org.apache.rocketmq.client.producer.DefaultMQProducer producer = new org.apache.rocketmq.client.producer.DefaultMQProducer(
            "rocketmq_manager_producer_" + System.currentTimeMillis());
        producer.setNamesrvAddr(connConfig.getNameServer());
        producer.start();
        try {
            org.apache.rocketmq.common.message.Message msg = new org.apache.rocketmq.common.message.Message(
                topic, tag != null && !tag.isEmpty() ? tag : null,
                keys != null && !keys.isEmpty() ? keys : null,
                body.getBytes("UTF-8"));
            org.apache.rocketmq.client.producer.SendResult sr = producer.send(msg);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", true);
            result.put("msgId", sr.getMsgId());
            result.put("status", sr.getSendStatus());
            result.put("topic", topic);
            result.put("messageSize", body.length());
            log.info("消息发送成功: msgId={}", sr.getMsgId());
            return result;
        } finally {
            producer.shutdown();
        }
    }
}
