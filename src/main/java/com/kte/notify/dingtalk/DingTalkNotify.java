package com.kte.notify.dingtalk;


import com.kte.notify.DingTalkConfig;
import com.kte.notify.MonitorMsg;
import com.kte.notify.MonitorMsgGenerator;
import com.kte.notify.dingtalk.dto.DingTalkAt;
import com.kte.notify.dingtalk.dto.Markdown;
import com.kte.notify.dingtalk.message.DingRobotMessage;
import com.kte.notify.dingtalk.message.MarkdownMessage;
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
import java.util.Map;

/**
 * Created by EalenXie on 2021/10/25 10:58
 * 钉钉通知
 */

@Component
@ConditionalOnProperty(prefix = DingTalkConfig.PREFIX, value = "enabled", havingValue = "true")
public class DingTalkNotify extends AbstractEventNotifier {
    @Resource
    private DingTalkConfig dingTalkConfig;

    private final InstanceRepository repository;

    private String contentPath;
    private static final Logger log = LoggerFactory.getLogger(DingTalkNotify.class);

    /**
     * 获取Linux下的IP地址
     */
    private static String getLinuxLocalIp() throws SocketException, UnknownHostException {
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        while (interfaces.hasMoreElements()) {
            NetworkInterface ni = interfaces.nextElement();
            if (isNotLoopNetwork(ni)) {
                Enumeration<InetAddress> ipAddresses = ni.getInetAddresses();
                while (ipAddresses.hasMoreElements()) {
                    InetAddress address = ipAddresses.nextElement();
                    if (isNotLoopIp(address)) {
                        return address.getHostAddress();
                    }
                }
            }
        }
        return InetAddress.getLocalHost().getHostAddress();
    }

    public static boolean isNotLoopNetwork(NetworkInterface ni) {
        return !ni.getName().contains("docker") && !ni.getName().contains("lo");
    }

    public static boolean isNotLoopIp(InetAddress address) {
        if (!address.isLoopbackAddress()) {
            String ip = address.getHostAddress();
            return !ip.contains("::") && !ip.contains("0:0:") && !ip.contains("fe80");
        }
        return false;
    }


    public DingTalkNotify(InstanceRepository repository, Environment environment) {
        super(repository);
        this.repository = repository;
        try {
            String ip;
            if ("Linux".equalsIgnoreCase(System.getProperty("os.name"))) {
                ip = getLinuxLocalIp();
            } else {
                ip = InetAddress.getLocalHost().getHostAddress();
            }
            String port = environment.getProperty("server.port");
            String contextPath = environment.getProperty("server.servlet.context-path");
            if (contextPath != null) {
                contentPath = String.format("%s://%s:%s%s", "http", ip, port, contextPath);
            } else {
                contentPath = String.format("%s://%s:%s", "http", ip, port);
            }
            log.info("获取contentPath:{}", contentPath);
        } catch (SocketException | UnknownHostException e) {
            // ig
        }
    }

    public void callDingDing(DingRobotMessage dingRobotMessage) {
        DingRobotAPI.callDingRobot(dingTalkConfig.getUrl(), dingRobotMessage, dingTalkConfig.getAccessToken(), dingTalkConfig.getSignKey());
    }

    /**
     * 从实例注册 metadata 中获取 namespace（多 namespace 聚合发现时由 DiscoveryClient 写入，
     * 优先取展示别名 namespace，其次取 nacos.namespace）
     */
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

    @Override
    @SuppressWarnings("all")
    protected Mono<Void> doNotify(@NonNull InstanceEvent event, @NonNull Instance instance) {
        if (dingTalkConfig.isStartUp()) {
            DingTalkAt at = dingTalkConfig.getAt();
            if (event instanceof InstanceStatusChangedEvent) {
                StatusInfo statusInfo = ((InstanceStatusChangedEvent) event).getStatusInfo();
                if (!statusInfo.getStatus().equals(StatusInfo.STATUS_UNKNOWN)) {
                    InstanceId instanceId = instance.getId();
                    String date = LocalDateTime.ofInstant(instance.getStatusTimestamp(), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    String serviceName = instance.getRegistration().getName();
                    MonitorMsg monitorMsg = MonitorMsgGenerator.genMonitorMessage(statusInfo, contentPath, serviceName, instanceId.toString(), date, MonitorMsgGenerator.getAtPersons(at), instance.getRegistration().getHealthUrl());
                    monitorMsg.setNamespace(resolveNamespace(instance));
                    Markdown markdown = new Markdown(monitorMsg.getTitle(), monitorMsg.toString());
                    MarkdownMessage message = new MarkdownMessage(markdown);
                    message.setAt(at);
                    callDingDing(message);
                }
            } else if (event instanceof InstanceDeregisteredEvent) {
                InstanceId instanceId = instance.getId();
                String date = LocalDateTime.ofInstant(instance.getStatusTimestamp(), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                String serviceName = instance.getRegistration().getName();
                Flux<Instance> instances = repository.findByName(serviceName);
                return instances.hasElements().doOnSuccess(hasElements -> {
                    MonitorMsg monitorMsg = MonitorMsgGenerator.getMonitorMsg(serviceName, contentPath, instanceId.toString(), date, MonitorMsgGenerator.getAtPersons(at), instance.getRegistration().getHealthUrl());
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
                    Markdown markdown = new Markdown(monitorMsg.getTitle(), monitorMsg.toString());
                    MarkdownMessage markdownMessage = new MarkdownMessage(markdown);
                    markdownMessage.setAt(at);
                    callDingDing(markdownMessage);
                }).then();
            }
        }
        return Mono.empty();
    }
}
