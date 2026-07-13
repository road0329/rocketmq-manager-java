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
import org.apache.rocketmq.common.protocol.body.ProducerConnection;
import org.apache.rocketmq.common.protocol.body.SubscriptionGroupWrapper;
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

    // ─── 预热 ─────────────────────────────────
    private final Object preWarmLock = new Object();
    private DefaultMQAdminExt preWarmedAdmin = null;
    private String preWarmedKey = null;
    private Thread preWarmThread = null;

    /** 构建 config 唯一键 — 用于判断预热是否匹配 */
    private String buildConfigKey(ConnectionConfig config) {
        return config.getNameServer() + "|" + config.isAuthEnabled() + "|"
            + (config.getAccessKey() != null ? config.getAccessKey() : "") + "|"
            + (config.getSecretKey() != null ? config.getSecretKey() : "") + "|"
            + config.isUseTLS();
    }

    /** 创建 Admin 实例（含 ACL 认证） */
    private DefaultMQAdminExt createAdmin(ConnectionConfig config) {
        if (config.isAuthEnabled() && config.getAccessKey() != null && !config.getAccessKey().isEmpty()) {
            try {
                org.apache.rocketmq.acl.common.SessionCredentials credentials =
                    new org.apache.rocketmq.acl.common.SessionCredentials(config.getAccessKey(), config.getSecretKey());
                org.apache.rocketmq.acl.common.AclClientRPCHook rpcHook =
                    new org.apache.rocketmq.acl.common.AclClientRPCHook(credentials);
                DefaultMQAdminExt a = new DefaultMQAdminExt(rpcHook);
                a.setNamesrvAddr(config.getNameServer());
                a.setMqClientApiTimeout(5000);
                return a;
            } catch (NoClassDefFoundError e) {
                log.warn("ACL 依赖不可用，回退到无认证模式: {}", e.getMessage());
            }
        }
        DefaultMQAdminExt a = new DefaultMQAdminExt();
        a.setNamesrvAddr(config.getNameServer());
        a.setMqClientApiTimeout(5000);
        return a;
    }

    /**
     * 预热 Admin 连接 — 在后台线程提前启动 admin.start()，避免连接时 15 秒阻塞。
     * 应用启动时自动调用，用户点击连接时如果配置匹配则直接复用。
     */
    public void preWarm(ConnectionConfig config) {
        final String key = buildConfigKey(config);
        synchronized (preWarmLock) {
            // 已有相同配置的预热 admin — 无需重复
            if (preWarmedKey != null && preWarmedKey.equals(key) && preWarmedAdmin != null) {
                log.debug("预热已存在，跳过: {}", config.getNameServer());
                return;
            }
            // 已有预热线程在跑 — 让它完成，如果 key 不匹配 connect() 会忽略
            if (preWarmThread != null && preWarmThread.isAlive()) {
                log.debug("预热线程仍在运行，跳过新预热请求");
                return;
            }
        }

        log.info("开始预热 Admin: {} ({})", config.getNameServer(), key.hashCode());
        preWarmThread = new Thread(() -> {
            try {
                DefaultMQAdminExt newAdmin = createAdmin(config);
                long t0 = System.currentTimeMillis();
                newAdmin.start();
                long elapsed = System.currentTimeMillis() - t0;
                synchronized (preWarmLock) {
                    // 如果之前的预热 admin 还在，先关闭
                    if (preWarmedAdmin != null) {
                        try { preWarmedAdmin.shutdown(); } catch (Exception ignored) {}
                    }
                    preWarmedAdmin = newAdmin;
                    preWarmedKey = key;
                }
                log.info("预热完成: {} (耗时 {}ms)", config.getNameServer(), elapsed);
            } catch (Exception e) {
                log.warn("预热失败: {} - {}", config.getNameServer(), e.getMessage());
                synchronized (preWarmLock) {
                    preWarmedAdmin = null;
                    preWarmedKey = null;
                }
            }
        }, "prewarm-admin");
        preWarmThread.setDaemon(true);
        preWarmThread.start();
    }

    // ─── 连接 ─────────────────────────────────

    public void connect(ConnectionConfig config) throws Exception {
        log.info("连接 RocketMQ NameServer: {} (auth={}, TLS={}, nsConfig={})",
            config.getNameServer(), config.isAuthEnabled(), config.isUseTLS(), config.isNsConfigEnabled());
        connConfig = config;
        final String key = buildConfigKey(config);

        // 1) 等待正在进行的预热线程（如果 key 匹配）
        Thread waitThread = null;
        synchronized (preWarmLock) {
            if (preWarmThread != null && preWarmThread.isAlive()) {
                waitThread = preWarmThread;
            }
        }
        if (waitThread != null) {
            log.info("等待预热线程完成...");
            try { waitThread.join(20000); } catch (InterruptedException ignored) {}
        }

        // 2) 检查是否有匹配的预热 admin 可复用
        DefaultMQAdminExt preWarmed = null;
        synchronized (preWarmLock) {
            if (preWarmedKey != null && preWarmedKey.equals(key) && preWarmedAdmin != null) {
                preWarmed = preWarmedAdmin;
                preWarmedAdmin = null;
                preWarmedKey = null;
            }
        }

        if (preWarmed != null) {
            // 复用预热的 admin — 无需再次 start()
            admin = preWarmed;
            log.info("复用预热的 Admin 连接: {}", config.getNameServer());
        } else {
            // 无匹配预热 — 创建并启动新 admin
            admin = createAdmin(config);
            long t0 = System.currentTimeMillis();
            admin.start();
            log.info("Admin 启动完成 (新创建, 耗时 {}ms)", System.currentTimeMillis() - t0);
        }

        log.info("RocketMQ 连接成功");

        // 后台预热 PullConsumer（首次 start() 需 10-15 秒，提前启动避免用户点"加载"时卡住）
        Thread preWarmPull = new Thread(() -> {
            try {
                ensurePullConsumer();
                if (pullConsumer != null) {
                    log.info("PullConsumer 预热完成");
                }
            } catch (Exception e) {
                log.warn("PullConsumer 预热失败: {}", e.getMessage());
            }
        }, "prewarm-pull");
        preWarmPull.setDaemon(true);
        preWarmPull.start();
    }

    public void disconnect() {
        // 清理预热 admin
        synchronized (preWarmLock) {
            if (preWarmedAdmin != null) {
                try { preWarmedAdmin.shutdown(); } catch (Exception e) { log.warn("关闭 preWarmedAdmin 失败: {}", e.getMessage()); }
                preWarmedAdmin = null;
                preWarmedKey = null;
            }
        }
        try { if (admin != null) admin.shutdown(); } catch (Exception e) { log.warn("关闭 admin 失败: {}", e.getMessage()); }
        try { if (pullConsumer != null) pullConsumer.shutdown(); } catch (Exception e) { log.warn("关闭 pullConsumer 失败: {}", e.getMessage()); }
        admin = null; pullConsumer = null;
    }

    public boolean isConnected() { return admin != null; }

    /** 延迟初始化 PullConsumer — 仅在首次拉取消息时调用 */
    private synchronized void ensurePullConsumer() {
        if (pullConsumer != null) return;
        if (connConfig == null) return;
        try {
            pullConsumer = new DefaultMQPullConsumer("rocketmq_manager_pull_" + System.currentTimeMillis());
            pullConsumer.setNamesrvAddr(connConfig.getNameServer());
            pullConsumer.setConsumerPullTimeoutMillis(5000);
            pullConsumer.start();
            log.info("PullConsumer 延迟初始化完成");
        } catch (Exception e) {
            log.error("PullConsumer 初始化失败: {}", e.getMessage());
            pullConsumer = null;
        }
    }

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

    /**
     * 一次性获取驾驶舱所需的全部数据 — 仅 2 次 API 调用拿集群核心数据
     * + 每 broker 1 次 getAllSubscriptionGroup 获取消费组（替代逐 Topic 扫描）
     * + 并行 examineConsumeStats 获取 TPS
     */
    public Map<String, Object> getDashboardData() throws Exception {
        log.debug("获取驾驶舱数据 (优化版)");
        // 1. 两次 API 调用拿到集群核心数据（替代原来 getClusterInfo+getBrokers+getTopics 共 5 次调用）
        ClusterInfo cluster = admin.examineBrokerClusterInfo();
        TopicList topicList = admin.fetchAllTopicList();

        // 2. 提取 clusterName
        String clusterName = "DefaultCluster";
        if (cluster.getClusterAddrTable() != null && !cluster.getClusterAddrTable().isEmpty()) {
            clusterName = cluster.getClusterAddrTable().keySet().iterator().next();
        }

        // 3. 提取 broker 列表 + MASTER 地址（用于查消费组）
        List<Map<String, Object>> brokers = new ArrayList<>();
        List<String> masterAddrs = new ArrayList<>();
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
                        brokers.add(b);
                        if (addrEntry.getKey() == 0) masterAddrs.add(addrEntry.getValue());
                    }
                }
            }
        }

        // 4. 提取 topic 列表
        List<String> topics = new ArrayList<>();
        if (topicList.getTopicList() != null) {
            topics.addAll(topicList.getTopicList());
            Collections.sort(topics);
        }

        // 5. 获取消费组 — 每个 MASTER broker 一次 getAllSubscriptionGroup（替代逐 Topic queryTopicConsumeByWho）
        Set<String> groupNames = getGroupNamesFromBrokers(masterAddrs);

        // 6. 并行获取消费组 TPS（替代逐个串行 examineConsumeStats）
        List<Map<String, Object>> consumers = getConsumerStatsParallel(groupNames);

        // 7. 计算 TPS
        double totalTps = 0;
        for (Map<String, Object> c : consumers) {
            Object tps = c.get("consumeTps");
            if (tps instanceof Number) totalTps += ((Number) tps).doubleValue();
        }

        // 8. 组装结果
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("clusterName", clusterName);
        data.put("brokers", brokers);
        data.put("topics", topics);
        data.put("consumers", consumers);
        data.put("totalTps", totalTps);
        data.put("brokerCount", brokers.size());
        data.put("topicCount", topics.size());
        data.put("consumerCount", consumers.size());

        log.info("驾驶舱数据: {} brokers, {} topics, {} consumers, TPS={}",
            brokers.size(), topics.size(), consumers.size(), String.format("%.1f", totalTps));
        return data;
    }

    /** 从 broker 端获取所有消费组名 — 每个 MASTER broker 一次 getAllSubscriptionGroup 调用 */
    private Set<String> getGroupNamesFromBrokers(List<String> masterAddrs) {
        Set<String> groupNames = new TreeSet<>();
        for (String addr : masterAddrs) {
            try {
                SubscriptionGroupWrapper sgw = admin.getAllSubscriptionGroup(addr, 3000);
                if (sgw != null && sgw.getSubscriptionGroupTable() != null) {
                    for (String g : sgw.getSubscriptionGroupTable().keySet()) {
                        // 过滤系统消费组
                        if (!g.startsWith("CID_RMQ_SYS_") && !g.equals("TOOLS_CONSUMER")
                            && !g.startsWith("FILTERSRV_") && !g.equals("SELF_TEST_TOPIC_GROUP")) {
                            groupNames.add(g);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("从 broker {} 获取消费组失败: {}", addr, e.getMessage());
            }
        }
        // 补充：通过 RETRY topic 获取可能遗漏的消费组
        try {
            TopicList topics = admin.fetchAllTopicList();
            if (topics != null && topics.getTopicList() != null) {
                for (String topic : topics.getTopicList()) {
                    if (topic.startsWith("%RETRY%")) {
                        groupNames.add(topic.substring(7));
                    }
                }
            }
        } catch (Exception e) {
            log.warn("通过 RETRY topic 补充消费组失败: {}", e.getMessage());
        }
        log.info("获取到 {} 个消费组", groupNames.size());
        return groupNames;
    }

    /** 并行获取消费组 TPS 和积压 — 最多 8 线程并发 */
    private List<Map<String, Object>> getConsumerStatsParallel(Set<String> groupNames) {
        List<Map<String, Object>> consumers = new ArrayList<>();
        if (groupNames == null || groupNames.isEmpty()) return consumers;

        int threads = Math.min(groupNames.size(), 8);
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(threads);
        List<java.util.concurrent.Future<Map<String, Object>>> futures = new ArrayList<>();

        for (final String group : groupNames) {
            futures.add(pool.submit(() -> {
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
                return g;
            }));
        }

        for (java.util.concurrent.Future<Map<String, Object>> f : futures) {
            try { consumers.add(f.get(5, java.util.concurrent.TimeUnit.SECONDS)); } catch (Exception e) { /* skip */ }
        }
        pool.shutdown();
        return consumers;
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

    /** Broker 配置列表（调用 getBrokerConfig API，返回真正的配置属性） */
    public List<Map<String, Object>> getBrokerConfig(String brokerAddr) throws Exception {
        log.debug("获取 Broker 配置: {}", brokerAddr);
        Properties props = admin.getBrokerConfig(brokerAddr);
        List<Map<String, Object>> result = new ArrayList<>();
        if (props != null) {
            List<String> keys = new ArrayList<>(props.stringPropertyNames());
            Collections.sort(keys);
            for (String key : keys) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("key", key);
                row.put("value", props.getProperty(key));
                result.add(row);
            }
        }
        log.info("Broker {} 配置: {} 项", brokerAddr, result.size());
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

    /** Topic 路由信息 — 返回 BrokerData 列表：brokerName, BrokerId, BrokerAddress */
    public List<Map<String, Object>> getTopicRouteInfo(String topic) throws Exception {
        log.debug("获取 Topic 路由: {}", topic);
        TopicRouteData route = admin.examineTopicRouteInfo(topic);
        List<Map<String, Object>> result = new ArrayList<>();
        if (route != null && route.getBrokerDatas() != null) {
            for (BrokerData bd : route.getBrokerDatas()) {
                if (bd.getBrokerAddrs() != null) {
                    for (Map.Entry<Long, String> addrEntry : bd.getBrokerAddrs().entrySet()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("brokerName", bd.getBrokerName());
                        row.put("BrokerId", addrEntry.getKey());
                        row.put("BrokerAddress", addrEntry.getValue());
                        result.add(row);
                    }
                }
            }
        }
        log.info("Topic {} 路由: {} 条", topic, result.size());
        return result;
    }

    /** Topic 配置 — 从路由数据的 QueueData 提取 brokerName,ReadQueueNums,WriteQueueNums,Permission,Order,Attributes */
    public List<Map<String, Object>> getTopicConfig(String topic) throws Exception {
        log.debug("获取 Topic 配置: {}", topic);
        TopicRouteData route = admin.examineTopicRouteInfo(topic);
        List<Map<String, Object>> result = new ArrayList<>();
        if (route != null && route.getQueueDatas() != null) {
            for (QueueData q : route.getQueueDatas()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("brokerName", q.getBrokerName());
                row.put("ReadQueueNums", q.getReadQueueNums());
                row.put("WriteQueueNums", q.getWriteQueueNums());
                // 解码 perm → 权限标签 (R=读, W=写)
                int perm = q.getPerm();
                StringBuilder permStr = new StringBuilder();
                if ((perm & 2) != 0) permStr.append("R");
                if ((perm & 4) != 0) permStr.append("W");
                if ((perm & 8) != 0) permStr.append("+");
                row.put("Permission", permStr.length() > 0 ? permStr.toString() : String.valueOf(perm));
                // Order — 从 topicSysFlag 判断 (bit 0x10 = order)
                int sysFlag = q.getTopicSysFlag();
                row.put("Order", (sysFlag & 0x10) != 0 ? "true" : "false");
                // Attributes — RocketMQ 4.9.3 不支持 Topic Attributes，返回空
                row.put("Attributes", "");
                result.add(row);
            }
        }
        log.info("Topic {} 配置: {} 条", topic, result.size());
        return result;
    }

    /** Topic 消费者详情 — 组合消费组名 + 消费进度 + 客户端连接信息 */
    public List<Map<String, Object>> getTopicConsumerDetails(String topic) throws Exception {
        log.debug("获取 Topic 消费者详情: {}", topic);
        GroupList gl = admin.queryTopicConsumeByWho(topic);
        List<Map<String, Object>> result = new ArrayList<>();
        if (gl != null && gl.getGroupList() != null) {
            for (String group : gl.getGroupList()) {
                // 收集该消费组的所有客户端 ID/地址
                List<String> clientIds = new ArrayList<>();
                List<String> clientAddrs = new ArrayList<>();
                try {
                    ConsumerConnection conn = admin.examineConsumerConnectionInfo(group);
                    if (conn != null && conn.getConnectionSet() != null) {
                        for (org.apache.rocketmq.common.protocol.body.Connection c : conn.getConnectionSet()) {
                            clientIds.add(c.getClientId());
                            clientAddrs.add(c.getClientAddr());
                        }
                    }
                } catch (Exception e) {
                    log.warn("获取消费组 {} 连接信息失败: {}", group, e.getMessage());
                }

                // 收集消费进度
                try {
                    ConsumeStats stats = admin.examineConsumeStats(group, topic);
                    if (stats != null && stats.getOffsetTable() != null) {
                        for (Map.Entry<MessageQueue, OffsetWrapper> entry : stats.getOffsetTable().entrySet()) {
                            MessageQueue mq = entry.getKey();
                            OffsetWrapper ow = entry.getValue();
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("ConsumerGroupName", group);
                            row.put("BrokerName", mq.getBrokerName());
                            row.put("QueueId", mq.getQueueId());
                            row.put("ConsumerClientId", String.join(",", clientIds));
                            row.put("ConsumerClientAddress", String.join(",", clientAddrs));
                            row.put("BrokerOffset", ow.getBrokerOffset());
                            row.put("ConsumerOffset", ow.getConsumerOffset());
                            row.put("Diff", ow.getBrokerOffset() - ow.getConsumerOffset());
                            row.put("PullOffset", "--"); // RocketMQ 4.9.3 无此字段
                            row.put("LastTimeStamp", ow.getLastTimestamp());
                            result.add(row);
                        }
                    }
                } catch (Exception e) {
                    log.warn("消费组 {} 统计失败: {}", group, e.getMessage());
                }
            }
        }
        log.info("Topic {} 消费者详情: {} 条", topic, result.size());
        return result;
    }

    /** Topic 生产者 — 需要指定生产者组名称，返回连接信息 */
    public List<Map<String, Object>> getTopicProducers(String producerGroup, String topic) throws Exception {
        log.debug("获取 Topic 生产者: group={}, topic={}", producerGroup, topic);
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            org.apache.rocketmq.common.protocol.body.ProducerConnection conn =
                admin.examineProducerConnectionInfo(producerGroup, topic);
            if (conn != null && conn.getConnectionSet() != null) {
                for (org.apache.rocketmq.common.protocol.body.Connection c : conn.getConnectionSet()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("ClientId", c.getClientId());
                    row.put("ClientAddress", c.getClientAddr());
                    row.put("Language", c.getLanguage());
                    row.put("Version", c.getVersion());
                    result.add(row);
                }
            }
        } catch (Exception e) {
            log.warn("获取生产者 {} 连接信息失败: {}", producerGroup, e.getMessage());
        }
        log.info("生产者 {} 客户端: {} 个", producerGroup, result.size());
        return result;
    }

    // ─── Consumer ─────────────────────────────

    public List<Map<String, Object>> getConsumerGroups() throws Exception {
        log.debug("获取消费组列表 (优化版)");
        // 获取 MASTER broker 地址列表
        ClusterInfo cluster = admin.examineBrokerClusterInfo();
        List<String> masterAddrs = new ArrayList<>();
        if (cluster.getBrokerAddrTable() != null) {
            for (BrokerData bd : cluster.getBrokerAddrTable().values()) {
                if (bd.getBrokerAddrs() != null) {
                    String addr = bd.getBrokerAddrs().get(0L); // MASTER brokerId=0
                    if (addr != null) masterAddrs.add(addr);
                }
            }
        }

        // 使用 getAllSubscriptionGroup 一次获取所有消费组（替代逐 Topic queryTopicConsumeByWho）
        Set<String> groupNames = getGroupNamesFromBrokers(masterAddrs);

        // 并行获取 TPS
        List<Map<String, Object>> result = getConsumerStatsParallel(groupNames);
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

    /** 消费组连接元信息 — consumeType, messageModel, consumeFromWhere 等 */
    public Map<String, Object> getConsumerConnectionInfo(String group) throws Exception {
        log.debug("获取消费组连接元信息: {}", group);
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            ConsumerConnection conn = admin.examineConsumerConnectionInfo(group);
            if (conn != null) {
                result.put("group", group);
                result.put("consumeType", String.valueOf(conn.getConsumeType()));
                result.put("messageModel", String.valueOf(conn.getMessageModel()));
                result.put("consumeFromWhere", String.valueOf(conn.getConsumeFromWhere()));
            }
        } catch (Exception e) {
            log.warn("获取消费组 {} 连接元信息失败: {}", group, e.getMessage());
            result.put("group", group);
        }
        // 补充消费统计
        try {
            ConsumeStats stats = admin.examineConsumeStats(group);
            result.put("consumeTps", stats.getConsumeTps());
            result.put("diffTotal", stats.computeTotalDiff());
        } catch (Exception e) {
            result.put("consumeTps", 0.0);
            result.put("diffTotal", 0L);
        }
        return result;
    }

    /** 消费组订阅信息 — 从 ConsumerConnection.getSubscriptionTable 获取 */
    public List<Map<String, Object>> getConsumerSubscriptions(String group) throws Exception {
        log.debug("获取消费组订阅: {}", group);
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            ConsumerConnection conn = admin.examineConsumerConnectionInfo(group);
            if (conn != null && conn.getSubscriptionTable() != null) {
                for (Map.Entry<String, org.apache.rocketmq.common.protocol.heartbeat.SubscriptionData> entry : conn.getSubscriptionTable().entrySet()) {
                    org.apache.rocketmq.common.protocol.heartbeat.SubscriptionData sub = entry.getValue();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("topic", sub.getTopic());
                    row.put("subExpression", sub.getSubString());
                    row.put("ExpressType", sub.getExpressionType());
                    result.add(row);
                }
            }
        } catch (Exception e) {
            log.warn("获取消费组 {} 订阅信息失败: {}", group, e.getMessage());
        }
        log.info("消费组 {} 订阅: {} 条", group, result.size());
        return result;
    }

    /** 消费组详细偏移 — 遍历订阅 topic，返回每队列的消费进度 */
    public List<Map<String, Object>> getConsumerOffsets(String group) throws Exception {
        log.debug("获取消费组偏移详情: {}", group);
        List<Map<String, Object>> result = new ArrayList<>();

        // 收集客户端信息
        List<String> clientIds = new ArrayList<>();
        List<String> clientAddrs = new ArrayList<>();
        Set<String> topics = new LinkedHashSet<>();
        try {
            ConsumerConnection conn = admin.examineConsumerConnectionInfo(group);
            if (conn != null) {
                if (conn.getConnectionSet() != null) {
                    for (org.apache.rocketmq.common.protocol.body.Connection c : conn.getConnectionSet()) {
                        clientIds.add(c.getClientId());
                        clientAddrs.add(c.getClientAddr());
                    }
                }
                if (conn.getSubscriptionTable() != null) {
                    topics.addAll(conn.getSubscriptionTable().keySet());
                }
            }
        } catch (Exception e) {
            log.warn("获取消费组 {} 连接信息失败: {}", group, e.getMessage());
        }

        ClusterInfo cluster = admin.examineBrokerClusterInfo();
        String clientIdStr = String.join(",", clientIds);
        String clientAddrStr = String.join(",", clientAddrs);

        // 遍历订阅的 topic 获取消费进度
        for (String topic : topics) {
            try {
                ConsumeStats stats = admin.examineConsumeStats(group, topic);
                if (stats != null && stats.getOffsetTable() != null) {
                    for (Map.Entry<MessageQueue, OffsetWrapper> entry : stats.getOffsetTable().entrySet()) {
                        MessageQueue mq = entry.getKey();
                        OffsetWrapper ow = entry.getValue();
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("topic", mq.getTopic());
                        row.put("brokerName", mq.getBrokerName());
                        row.put("queueId", mq.getQueueId());
                        row.put("consumerClientId", clientIdStr);
                        row.put("consumerClientAddress", clientAddrStr);
                        row.put("brokerOffset", ow.getBrokerOffset());
                        row.put("consumerOffset", ow.getConsumerOffset());
                        row.put("diff", ow.getBrokerOffset() - ow.getConsumerOffset());
                        row.put("pullOffset", "--");
                        row.put("lastTimestamp", ow.getLastTimestamp());
                        result.add(row);
                    }
                }
            } catch (Exception e) {
                log.warn("消费组 {} 在 topic {} 消费进度获取失败: {}", group, topic, e.getMessage());
            }
        }

        // 如果通过订阅获取不到，尝试不带 topic 过滤
        if (result.isEmpty()) {
            try {
                ConsumeStats stats = admin.examineConsumeStats(group);
                if (stats != null && stats.getOffsetTable() != null) {
                    for (Map.Entry<MessageQueue, OffsetWrapper> entry : stats.getOffsetTable().entrySet()) {
                        MessageQueue mq = entry.getKey();
                        OffsetWrapper ow = entry.getValue();
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("topic", mq.getTopic());
                        row.put("brokerName", mq.getBrokerName());
                        row.put("queueId", mq.getQueueId());
                        row.put("consumerClientId", clientIdStr);
                        row.put("consumerClientAddress", clientAddrStr);
                        row.put("brokerOffset", ow.getBrokerOffset());
                        row.put("consumerOffset", ow.getConsumerOffset());
                        row.put("diff", ow.getBrokerOffset() - ow.getConsumerOffset());
                        row.put("pullOffset", "--");
                        row.put("lastTimestamp", ow.getLastTimestamp());
                        result.add(row);
                    }
                }
            } catch (Exception e) {
                log.warn("消费组 {} 全部消费进度获取失败: {}", group, e.getMessage());
            }
        }

        log.info("消费组 {} 偏移详情: {} 条", group, result.size());
        return result;
    }

    /** 跳过消息堆积 — 使用 resetOffsetByTimestamp 重置到当前时间，各队列回到最新位点 */
    public String skipAccumulation(String group) throws Exception {
        log.info("跳过消费组 {} 消息堆积", group);
        Set<String> topics = getSubscribedTopics(group);
        long now = System.currentTimeMillis();
        int count = 0;
        for (String topic : topics) {
            try {
                admin.resetOffsetByTimestamp(group, topic, now, true);
                count++;
            } catch (Exception e) {
                log.warn("跳过 topic {} 堆积失败: {}", topic, e.getMessage());
            }
        }
        return "已跳过 " + count + " 个 Topic 的消息堆积";
    }

    /** 重置消费组偏移量到指定位点 — 使用 resetOffsetNew 将所有队列重置到同一 offset */
    public String resetOffsetByQueue(String group, long targetOffset) throws Exception {
        log.info("重置消费组 {} 偏移量到 {}", group, targetOffset);
        Set<String> topics = getSubscribedTopics(group);
        int count = 0;
        for (String topic : topics) {
            try {
                admin.resetOffsetNew(group, topic, targetOffset);
                count++;
            } catch (Exception e) {
                log.warn("重置 topic {} 偏移量失败: {}", topic, e.getMessage());
            }
        }
        return "已重置 " + count + " 个 Topic 的偏移量到 " + targetOffset;
    }

    /** 按时间戳重置消费组偏移量 — 各队列回到时间戳对应的位点 */
    public String resetOffsetByTimestamp(String group, long timestamp) throws Exception {
        log.info("按时间戳 {} 重置消费组 {} 偏移量", timestamp, group);
        Set<String> topics = getSubscribedTopics(group);
        int count = 0;
        for (String topic : topics) {
            try {
                admin.resetOffsetByTimestamp(group, topic, timestamp, true);
                count++;
            } catch (Exception e) {
                log.warn("按时间戳重置 topic {} 偏移量失败: {}", topic, e.getMessage());
            }
        }
        return "已按时间戳重置 " + count + " 个 Topic 的偏移量";
    }

    /** 获取消费组订阅的 topic 列表 */
    private Set<String> getSubscribedTopics(String group) {
        Set<String> topics = new LinkedHashSet<>();
        try {
            ConsumerConnection conn = admin.examineConsumerConnectionInfo(group);
            if (conn != null && conn.getSubscriptionTable() != null) {
                topics.addAll(conn.getSubscriptionTable().keySet());
            }
        } catch (Exception e) {
            log.warn("获取消费组 {} 订阅 topic 失败: {}", group, e.getMessage());
        }
        return topics;
    }

    // ─── 消息 ─────────────────────────────────

    /** 用 PullConsumer 拉取消息 */
    /** 拉取消息 — earliest=true从最早拉, earliest=false从最新拉 */
    public List<Map<String, Object>> pullMessages(String topic, int maxNum, boolean earliest) throws Exception {
        log.debug("拉取消息: topic={}, max={}, earliest={}", topic, maxNum, earliest);
        // 延迟初始化 pullConsumer——仅在首次拉取消息时启动
        ensurePullConsumer();
        List<Map<String, Object>> result = new ArrayList<>();
        if (pullConsumer == null) {
            log.warn("PullConsumer 初始化失败");
            return result;
        }

        Set<MessageQueue> mqs = pullConsumer.fetchSubscribeMessageQueues(topic);
        log.debug("Topic {} 有 {} 个队列", topic, mqs.size());

        if (!earliest) {
            // 最新模式: 从每个队列末尾拉最近的消息，按队列数均匀分配
            int queueCount = mqs.size();
            int perQueue = Math.max(1, maxNum / Math.max(1, queueCount));
            for (MessageQueue mq : mqs) {
                if (result.size() >= maxNum) break;
                long maxOffset = pullConsumer.maxOffset(mq);
                long minOffset = pullConsumer.minOffset(mq);
                int remain = maxNum - result.size();
                int pullSize = Math.min(Math.min(remain, perQueue), 32);
                long startOffset = Math.max(minOffset, maxOffset - pullSize);
                try {
                    PullResult pr = pullConsumer.pull(mq, "*", startOffset, pullSize);
                    if (pr.getPullStatus() == PullStatus.FOUND && pr.getMsgFoundList() != null) {
                        for (MessageExt msg : pr.getMsgFoundList()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("msgId", msg.getMsgId());
                            // MessageExt: getMsgId() 返回 offsetMsgId(物理ID); UniqueKey 通过属性获取
                            row.put("uniqKey", msg.getProperty("UNIQ_KEY") != null ? msg.getProperty("UNIQ_KEY") : msg.getMsgId());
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
        } else {
            // 最早模式: 从每个队列起始位置依次拉取
            for (MessageQueue mq : mqs) {
                if (result.size() >= maxNum) break;
                long startOffset = pullConsumer.minOffset(mq);
                int remain = maxNum - result.size();
                try {
                    PullResult pr = pullConsumer.pull(mq, "*", startOffset, Math.min(remain, 32));
                    if (pr.getPullStatus() == PullStatus.FOUND && pr.getMsgFoundList() != null) {
                        for (MessageExt msg : pr.getMsgFoundList()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            row.put("msgId", msg.getMsgId());
                            // MessageExt: getMsgId() 返回 offsetMsgId(物理ID); UniqueKey 通过属性获取
                            row.put("uniqKey", msg.getProperty("UNIQ_KEY") != null ? msg.getProperty("UNIQ_KEY") : msg.getMsgId());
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
        }
        log.info("拉取到 {} 条消息", result.size());
        return result;
    }

    /** 按 Offset 拉取消息 — 从指定 offset 开始拉取 maxNum 条 */
    public List<Map<String, Object>> pullMessagesByOffset(String topic, long offset, int maxNum) throws Exception {
        log.debug("按Offset拉取: topic={}, offset={}, max={}", topic, offset, maxNum);
        ensurePullConsumer();
        List<Map<String, Object>> result = new ArrayList<>();
        if (pullConsumer == null) { log.warn("PullConsumer 初始化失败"); return result; }

        Set<MessageQueue> mqs = pullConsumer.fetchSubscribeMessageQueues(topic);
        log.debug("Topic {} 有 {} 个队列", topic, mqs.size());

        for (MessageQueue mq : mqs) {
            if (result.size() >= maxNum) break;
            int remain = maxNum - result.size();
            try {
                PullResult pr = pullConsumer.pull(mq, "*", offset, Math.min(remain, 32));
                if (pr.getPullStatus() == PullStatus.FOUND && pr.getMsgFoundList() != null) {
                    for (MessageExt msg : pr.getMsgFoundList()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("msgId", msg.getMsgId());
                        row.put("uniqKey", msg.getProperty("UNIQ_KEY") != null ? msg.getProperty("UNIQ_KEY") : msg.getMsgId());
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
                log.warn("拉取队列 {} offset {} 失败: {}", mq, offset, e.getMessage());
            }
        }
        log.info("按Offset拉取到 {} 条消息", result.size());
        return result;
    }

    /** 按时间戳拉取消息 — 查找 storeTimestamp >= timestamp 的消息 */
    public List<Map<String, Object>> pullMessagesByTimestamp(String topic, long timestamp, int maxNum) throws Exception {
        log.debug("按时间拉取: topic={}, timestamp={}, max={}", topic, timestamp, maxNum);
        ensurePullConsumer();
        List<Map<String, Object>> result = new ArrayList<>();
        if (pullConsumer == null) { log.warn("PullConsumer 初始化失败"); return result; }

        Set<MessageQueue> mqs = pullConsumer.fetchSubscribeMessageQueues(topic);
        log.debug("Topic {} 有 {} 个队列", topic, mqs.size());

        for (MessageQueue mq : mqs) {
            if (result.size() >= maxNum) break;
            try {
                long offsetFromTimestamp = pullConsumer.searchOffset(mq, timestamp);
                log.debug("队列 {} 时间 {} → offset {}", mq, timestamp, offsetFromTimestamp);
                int remain = maxNum - result.size();
                PullResult pr = pullConsumer.pull(mq, "*", offsetFromTimestamp, Math.min(remain, 32));
                if (pr.getPullStatus() == PullStatus.FOUND && pr.getMsgFoundList() != null) {
                    for (MessageExt msg : pr.getMsgFoundList()) {
                        // 只保留 storeTimestamp >= 指定时间 的消息
                        if (msg.getStoreTimestamp() < timestamp) continue;
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("msgId", msg.getMsgId());
                        row.put("uniqKey", msg.getProperty("UNIQ_KEY") != null ? msg.getProperty("UNIQ_KEY") : msg.getMsgId());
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
                log.warn("按时间拉取队列 {} 失败: {}", mq, e.getMessage());
            }
        }
        log.info("按时间拉取到 {} 条消息", result.size());
        return result;
    }

    /** 按 msgId 查看消息 — 支持两种ID格式(offsetMsgId和UniqueKey) */
    public Map<String, Object> viewMessage(String topic, String msgId) throws Exception {
        log.debug("查看消息: topic={}, msgId={}", topic, msgId);
        Map<String, Object> row = new LinkedHashMap<>();
        try {
            // admin.viewMessage 内部先尝试按 offsetMsgId 格式解析，失败则按 UniqueKey 查询
            MessageExt msg = admin.viewMessage(topic, msgId);
            if (msg != null) {
                row.put("msgId", msg.getMsgId());
                if (msg instanceof org.apache.rocketmq.common.message.MessageClientExt) {
                    row.put("uniqKey", msg.getMsgId());
                    row.put("offsetMsgId", ((org.apache.rocketmq.common.message.MessageClientExt)msg).getOffsetMsgId());
                } else {
                    row.put("uniqKey", msg.getProperty("UNIQ_KEY") != null ? msg.getProperty("UNIQ_KEY") : msg.getMsgId());
                    row.put("offsetMsgId", msg.getMsgId());
                }
                row.put("queueId", msg.getQueueId());
                row.put("queueOffset", msg.getQueueOffset());
                row.put("tags", msg.getTags());
                row.put("keys", msg.getKeys());
                row.put("body", new String(msg.getBody(), "UTF-8"));
                row.put("bornTimestamp", msg.getBornTimestamp());
                row.put("storeTimestamp", msg.getStoreTimestamp());
                return row;
            }
        } catch (Exception e) {
            log.warn("admin.viewMessage 直接查找失败: {}", e.getMessage());
        }
        // Fallback: 如果直接查失败(如offsetMsgId格式不匹配broker)，尝试按 UniqueKey 查询
        try {
            long end = System.currentTimeMillis();
            long begin = end - 30L * 24 * 60 * 60 * 1000;
            org.apache.rocketmq.client.QueryResult qr = admin.queryMessage(topic, msgId, 1, begin, end);
            if (qr != null && qr.getMessageList() != null && !qr.getMessageList().isEmpty()) {
                MessageExt msg = qr.getMessageList().get(0);
                row.put("msgId", msg.getMsgId());
                row.put("uniqKey", msg.getProperty("UNIQ_KEY") != null ? msg.getProperty("UNIQ_KEY") : msg.getMsgId());
                row.put("queueId", msg.getQueueId());
                row.put("queueOffset", msg.getQueueOffset());
                row.put("tags", msg.getTags());
                row.put("keys", msg.getKeys());
                row.put("body", new String(msg.getBody(), "UTF-8"));
                row.put("bornTimestamp", msg.getBornTimestamp());
                row.put("storeTimestamp", msg.getStoreTimestamp());
                return row;
            }
        } catch (Exception e2) {
            log.warn("Fallback UniqueKey 查询也失败: {}", e2.getMessage());
        }
        return row; // 返回空 map 表示未找到
    }

    /** 按 msgKey 查看消息 — 使用 RocketMQ admin API queryMessageByKey */
    public Map<String, Object> viewMessageByKey(String msgKey) throws Exception {
        log.debug("查看消息 (by key): key={}", msgKey);
        // RocketMQ 4.9.3 admin API 不直接提供按 key 查单条的方法
        // 使用 pullConsumer 的方式：遍历 topic 查找匹配 key 的消息
        // 这里先返回 null，让 UI 层 fallback 到遍历方式
        return null;
    }

    /** 按消息 Key 在指定 Topic 中查询消息 — 使用 admin.queryMessage */
    public List<Map<String, Object>> queryMessagesByKey(String topic, String msgKey) throws Exception {
        log.debug("按Key查询消息: topic={}, key={}", topic, msgKey);
        List<Map<String, Object>> result = new ArrayList<>();
        // 查询最近 30 天的消息，最多返回 32 条
        long end = System.currentTimeMillis();
        long begin = end - 30L * 24 * 60 * 60 * 1000;
        org.apache.rocketmq.client.QueryResult qr;
        try {
            qr = admin.queryMessage(topic, msgKey, 32, begin, end);
        } catch (org.apache.rocketmq.client.exception.MQClientException e) {
            // code 208 = QUERY_NOT_FOUND: RocketMQ 找不到匹配 Key 的消息时抛异常而非返回空列表
            if (e.getResponseCode() == org.apache.rocketmq.common.protocol.ResponseCode.QUERY_NOT_FOUND) {
                log.info("未找到匹配 Key 的消息 (topic={}, key={})", topic, msgKey);
                return result;
            }
            throw e;
        }
        if (qr != null && qr.getMessageList() != null) {
            for (MessageExt msg : qr.getMessageList()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("msgId", msg.getMsgId());
                row.put("uniqKey", msg.getProperty("UNIQ_KEY") != null ? msg.getProperty("UNIQ_KEY") : msg.getMsgId());
                row.put("topic", msg.getTopic());
                row.put("queueId", msg.getQueueId());
                row.put("queueOffset", msg.getQueueOffset());
                row.put("tags", msg.getTags() != null ? msg.getTags() : "");
                row.put("keys", msg.getKeys() != null ? msg.getKeys() : "");
                byte[] body = msg.getBody();
                row.put("bodySize", body != null ? body.length : 0);
                row.put("body", body != null ? new String(body, "UTF-8") : "");
                row.put("bornTimestamp", msg.getBornTimestamp());
                row.put("storeTimestamp", msg.getStoreTimestamp());
                row.put("bornHost", String.valueOf(msg.getBornHost()));
                row.put("storeHost", String.valueOf(msg.getStoreHost()));
                result.add(row);
            }
        }
        log.info("按Key查询到 {} 条消息 (topic={}, key={})", result.size(), topic, msgKey);
        return result;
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
