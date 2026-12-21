package com.kte.discovery;

import com.alibaba.cloud.nacos.NacosServiceInstance;
import com.alibaba.cloud.nacos.discovery.NacosServiceDiscovery;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.pojo.Instance;
import com.alibaba.nacos.api.naming.pojo.ListView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import javax.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 聚合多个 Nacos namespace 的 DiscoveryClient。
 * <p>
 * 每个 namespace 返回的服务名为 {@code 别名 + 分隔符 + 原服务名}（别名为空时不加前缀），
 * 并把 namespace 信息写入实例 metadata（key: namespace / nacos.namespace），
 * 这样同名服务（如 dev / prod 都有 sdzd-query）在 SBA 中不会混在一起。
 *
 * @author kte
 */
public class MultiNacosDiscoveryClient implements DiscoveryClient {

    private static final Logger log = LoggerFactory.getLogger(MultiNacosDiscoveryClient.class);

    private static final int SERVICE_PAGE_SIZE = 500;

    private final List<NamespaceTarget> targets;

    private final String group;

    private final String separator;

    /**
     * namespace 服务列表缓存：仅在查询 Nacos 异常时兜底使用，避免短暂网络抖动导致 SBA 误判实例下线
     */
    private final Map<String, List<String>> serviceNameCache = new ConcurrentHashMap<>();

    /**
     * 服务实例缓存：仅在查询 Nacos 异常时兜底使用
     */
    private final Map<String, List<ServiceInstance>> instanceCache = new ConcurrentHashMap<>();

    public MultiNacosDiscoveryClient(List<NamespaceTarget> targets, String group, String separator) {
        this.targets = targets;
        this.group = group;
        this.separator = separator;
    }

    @Override
    public String description() {
        return "KTE multi-namespace nacos discovery client";
    }

    @Override
    public List<String> getServices() {
        List<String> serviceKeys = new ArrayList<>();
        for (NamespaceTarget target : targets) {
            String cacheKey = target.getAlias() + "|" + target.getNamespaceId();
            try {
                List<String> namespaceKeys = new ArrayList<>();
                int pageNo = 1;
                while (true) {
                    ListView<String> page = target.getNamingService().getServicesOfServer(pageNo, SERVICE_PAGE_SIZE, group);
                    List<String> data = page == null ? null : page.getData();
                    if (data == null || data.isEmpty()) {
                        break;
                    }
                    for (String serviceName : data) {
                        namespaceKeys.add(target.toServiceKey(serviceName, separator));
                    }
                    if (data.size() < SERVICE_PAGE_SIZE) {
                        break;
                    }
                    pageNo++;
                }
                serviceNameCache.put(cacheKey, namespaceKeys);
                serviceKeys.addAll(namespaceKeys);
            } catch (NacosException e) {
                log.error("获取 Nacos namespace [{}] 服务列表失败，使用上次缓存结果", target.getNamespaceId(), e);
                List<String> cached = serviceNameCache.get(cacheKey);
                if (cached != null) {
                    serviceKeys.addAll(cached);
                }
            }
        }
        return serviceKeys;
    }

    @Override
    public List<ServiceInstance> getInstances(String serviceKey) {
        NamespaceTarget target = findTarget(serviceKey);
        if (target == null) {
            log.warn("未找到服务 [{}] 对应的 Nacos namespace 配置", serviceKey);
            return Collections.emptyList();
        }
        String serviceName = target.toServiceName(serviceKey, separator);
        try {
            List<Instance> instances = target.getNamingService().selectInstances(serviceName, group, true);
            List<ServiceInstance> result = new ArrayList<>(instances.size());
            for (Instance instance : instances) {
                ServiceInstance serviceInstance = NacosServiceDiscovery.hostToServiceInstance(instance, serviceKey);
                if (!(serviceInstance instanceof NacosServiceInstance) || serviceInstance.getMetadata() == null) {
                    continue;
                }
                serviceInstance.getMetadata().put("namespace", target.getDisplayNamespace());
                serviceInstance.getMetadata().put("nacos.namespace", target.getNamespaceId());
                result.add(serviceInstance);
            }
            instanceCache.put(serviceKey, result);
            return result;
        } catch (NacosException e) {
            log.error("获取 Nacos namespace [{}] 服务 [{}] 实例列表失败，使用上次缓存结果",
                    target.getNamespaceId(), serviceName, e);
            List<ServiceInstance> cached = instanceCache.get(serviceKey);
            return cached == null ? Collections.<ServiceInstance>emptyList() : cached;
        }
    }

    private NamespaceTarget findTarget(String serviceKey) {
        for (NamespaceTarget target : targets) {
            String prefix = target.getServiceKeyPrefix(separator);
            if (!prefix.isEmpty() && serviceKey.startsWith(prefix)) {
                return target;
            }
        }
        // 未配置别名前缀的场景（兼容原单 namespace 行为）
        for (NamespaceTarget target : targets) {
            if (target.getAlias().isEmpty()) {
                return target;
            }
        }
        return null;
    }

    @PreDestroy
    public void destroy() {
        for (NamespaceTarget target : targets) {
            try {
                target.getNamingService().shutDown();
            } catch (Exception e) {
                log.warn("关闭 Nacos NamingService 失败, namespace=[{}]", target.getNamespaceId(), e);
            }
        }
    }

    /**
     * 一个 Nacos namespace 对应的目标信息
     */
    public static class NamespaceTarget {

        /**
         * 展示别名，同时作为服务名前缀；为空表示不加前缀
         */
        private final String alias;

        /**
         * Nacos namespaceId，空字符串表示 public
         */
        private final String namespaceId;

        private final NamingService namingService;

        public NamespaceTarget(String alias, String namespaceId, NamingService namingService) {
            this.alias = alias == null ? "" : alias;
            this.namespaceId = namespaceId == null ? "" : namespaceId;
            this.namingService = namingService;
        }

        public String getAlias() {
            return alias;
        }

        public String getNamespaceId() {
            return namespaceId;
        }

        public NamingService getNamingService() {
            return namingService;
        }

        /**
         * metadata 中展示用的 namespace 名称：有别名用别名，否则用 namespaceId，public 用 "public"
         */
        public String getDisplayNamespace() {
            if (!alias.isEmpty()) {
                return alias;
            }
            return namespaceId.isEmpty() ? "public" : namespaceId;
        }

        public String getServiceKeyPrefix(String separator) {
            return alias.isEmpty() ? "" : alias + separator;
        }

        public String toServiceKey(String serviceName, String separator) {
            return getServiceKeyPrefix(separator) + serviceName;
        }

        public String toServiceName(String serviceKey, String separator) {
            String prefix = getServiceKeyPrefix(separator);
            return prefix.isEmpty() ? serviceKey : serviceKey.substring(prefix.length());
        }
    }
}