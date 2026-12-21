package com.kte.notify.wecom;

import com.kte.notify.MonitorMsg;
import com.kte.notify.MonitorMsgGenerator;
import com.kte.notify.WeComConfig;
import de.codecentric.boot.admin.server.domain.entities.Instance;
import de.codecentric.boot.admin.server.domain.entities.InstanceRepository;
import de.codecentric.boot.admin.server.domain.events.InstanceDeregisteredEvent;
import de.codecentric.boot.admin.server.domain.events.InstanceEvent;
import de.codecentric.boot.admin.server.domain.events.InstanceStatusChangedEvent;
import de.codecentric.boot.admin.server.domain.values.InstanceId;
import de.codecentric.boot.admin.server.domain.values.StatusInfo;
import de.codecentric.boot.admin.server.notify.AbstractEventNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.commons.util.InetUtils;
import org.springframework.core.env.Environment;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.annotation.Resource;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;

/**
 * 企业微信群机器人通知，与钉钉通知通过 we-com.enabled / ding-talk.enabled 独立开关切换
 */
@Component
@ConditionalOnProperty(prefix = WeComConfig.PREFIX, value = "enabled", havingValue = "true")
public class WeComNotify extends AbstractEventNotifier {

    @Resource
    private WeComConfig weComConfig;

    private final InstanceRepository repository;

    private String contentPath;

    private static final Logger log = LoggerFactory.getLogger(WeComNotify.class);

    public WeComNotify(InstanceRepository repository, Environment environment, InetUtils inetUtils) {
        super(repository);
        this.repository = repository;
        try {
            String ip;
            String configuredIp = environment.getProperty("spring.cloud.nacos.discovery.ip");
            if (configuredIp != null && !configuredIp.trim().isEmpty()) {
                ip = configuredIp.trim();
            } else {
                // 复用 InetUtils 选择逻辑，期间会遵循 spring.cloud.inetutils.preferred-networks / ignored-interfaces
                ip = inetUtils.findFirstNonLoopbackHostInfo().getIpAddress();
            }
            String port = environment.getProperty("server.port");
            String contextPath = environment.getProperty("server.servlet.context-path");
            if (contextPath != null) {
                contentPath = String.format("%s://%s:%s%s", "http", ip, port, contextPath);
            } else {
                contentPath = String.format("%s://%s:%s", "http", ip, port);
            }
            log.info("企业微信通知 contentPath:{}", contentPath);
        } catch (Exception e) {
            log.warn("企业微信通知初始化 contentPath 失败", e);
        }
    }

    private String getAtPersons() {
        List<String> userIds = weComConfig.getAtUserIds();
        if (userIds == null || userIds.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (String userId : userIds) {
            if (userId != null && !userId.trim().isEmpty()) {
                sb.append("<@").append(userId.trim()).append(">");
            }
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    private String resolveNamespace(Instance instance) {
        if (instance == null || instance.getRegistration() == null
                || instance.getRegistration().getMetadata() == null) {
            return null;
        }
        Map<String, String> metadata = instance.getRegistration().getMetadata();
        String namespace = metadata.get("namespace");
        if (namespace == null || namespace.trim().isEmpty()) {
            namespace = metadata.get("nacos.namespace");
        }
        return namespace;
    }

    private void send(MonitorMsg monitorMsg) {
        String content = WeComMsgFormatter.format(monitorMsg);
        WeComRobotAPI.sendMarkdown(weComConfig.getUrl(), weComConfig.getKey(), content);
    }

    @Override
    @SuppressWarnings("all")
    protected Mono<Void> doNotify(@NonNull InstanceEvent event, @NonNull Instance instance) {
        if (weComConfig.isStartUp()) {
            String at = getAtPersons();
            if (event instanceof InstanceStatusChangedEvent) {
                StatusInfo statusInfo = ((InstanceStatusChangedEvent) event).getStatusInfo();
                if (!statusInfo.getStatus().equals(StatusInfo.STATUS_UNKNOWN)) {
                    InstanceId instanceId = instance.getId();
                    String date = LocalDateTime.ofInstant(instance.getStatusTimestamp(), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    String serviceName = instance.getRegistration().getName();
                    MonitorMsg monitorMsg = MonitorMsgGenerator.genMonitorMessage(statusInfo, contentPath, serviceName, instanceId.toString(), date, at, instance.getRegistration().getHealthUrl());
                    monitorMsg.setNamespace(resolveNamespace(instance));
                    send(monitorMsg);
                }
            } else if (event instanceof InstanceDeregisteredEvent) {
                InstanceId instanceId = instance.getId();
                String date = LocalDateTime.ofInstant(instance.getStatusTimestamp(), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                String serviceName = instance.getRegistration().getName();
                Flux<Instance> instances = repository.findByName(serviceName);
                return instances.hasElements().doOnSuccess(hasElements -> {
                    MonitorMsg monitorMsg = MonitorMsgGenerator.getMonitorMsg(serviceName, contentPath, instanceId.toString(), date, at, instance.getRegistration().getHealthUrl());
                    monitorMsg.setNamespace(resolveNamespace(instance));
                    if (Boolean.FALSE == hasElements) {
                        monitorMsg.setStatus("DEAD");
                        monitorMsg.setTitle("完全挂掉");
                        monitorMsg.setFaceEmoji("\uD83D\uDE31");
                        monitorMsg.setStatusEmoji("☠️");
                        monitorMsg.setColor("#AE0000");
                        monitorMsg.setMessage("服务无任何可用实例,请进行紧急恢复");
                    } else {
                        monitorMsg.setTitle("注销");
                        monitorMsg.setFaceEmoji("\uD83D\uDE28");
                        monitorMsg.setStatusEmoji("\uD83D\uDC80");
                        monitorMsg.setColor("#AE0000");
                        monitorMsg.setMessage("此实例已经注销");
                        monitorMsg.setStatus("DE_REGISTERED");
                    }
                    send(monitorMsg);
                }).then();
            }
        }
        return Mono.empty();
    }
}
