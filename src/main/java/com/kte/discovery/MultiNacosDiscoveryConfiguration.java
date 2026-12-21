package com.kte.discovery;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.naming.NamingFactory;
import com.alibaba.nacos.api.naming.NamingService;
import de.codecentric.boot.admin.server.cloud.discovery.InstanceDiscoveryListener;
import de.codecentric.boot.admin.server.cloud.discovery.ServiceInstanceConverter;
import de.codecentric.boot.admin.server.domain.entities.InstanceRepository;
import de.codecentric.boot.admin.server.services.InstanceRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 多 namespace 监控配置。
 * <p>
 * 不再把 {@link MultiNacosDiscoveryClient} 注册为 {@link DiscoveryClient} Bean：
 * Spring Cloud 的 CompositeDiscoveryClientAutoConfiguration 已经注册了一个 @Primary 的
 * compositeDiscoveryClient，如果再定义 @Primary DiscoveryClient，会导致
 * DiscoveryClientHealthIndicator 注入时出现 "more than one 'primary' bean found" 异常。
 * 这里改为直接接管 SBA 的 InstanceDiscoveryListener Bean，把多 namespace 的客户端交给它使用，
 * 原 SBA 自动配置的 InstanceDiscoveryListener 因为有 @ConditionalOnMissingBean 会自动退回。
 *
 * @author kte
 */
@Configuration
@EnableConfigurationProperties(MultiNacosDiscoveryProperties.class)
@ConditionalOnClass({DiscoveryClient.class, NamingService.class, InstanceDiscoveryListener.class})
@ConditionalOnProperty(prefix = "kte.discovery.nacos", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MultiNacosDiscoveryConfiguration {

    private static final Logger log = LoggerFactory.getLogger(MultiNacosDiscoveryConfiguration.class);

    /**
     * 持有并管理多 namespace 客户端生命周期（避免作为 DiscoveryClient Bean 进入容器引发冲突）
     */
    @Bean
    public MultiNacosDiscoveryHolder multiNacosDiscoveryHolder(NacosDiscoveryProperties nacosDiscoveryProperties,
                                                               MultiNacosDiscoveryProperties properties) throws Exception {
        return new MultiNacosDiscoveryHolder(buildMultiNacosDiscoveryClient(nacosDiscoveryProperties, properties));
    }

    /**
     * 替换 SBA 自动配置的 InstanceDiscoveryListener（属性前缀保持一致：spring.boot.admin.discovery.*）
     */
    @Bean
    @ConfigurationProperties(prefix = "spring.boot.admin.discovery")
    public InstanceDiscoveryListener instanceDiscoveryListener(ServiceInstanceConverter serviceInstanceConverter,
                                                               InstanceRegistry registry,
                                                               InstanceRepository repository,
                                                               MultiNacosDiscoveryHolder holder) {
        InstanceDiscoveryListener listener = new InstanceDiscoveryListener(holder.getClient(), registry, repository);
        listener.setConverter(serviceInstanceConverter);
        return listener;
    }

    private MultiNacosDiscoveryClient buildMultiNacosDiscoveryClient(NacosDiscoveryProperties nacosDiscoveryProperties,
                                                                     MultiNacosDiscoveryProperties properties) throws Exception {
        Map<String, String> namespaces = properties.getNamespaces();
        if (namespaces == null || namespaces.isEmpty()) {
            // 兼容原行为：未配置多 namespace 时只查当前 profile 的 namespace，且服务名不加前缀
            namespaces = new LinkedHashMap<>();
            namespaces.put("", nacosDiscoveryProperties.getNamespace() == null ? "" : nacosDiscoveryProperties.getNamespace());
        }
        String group = StringUtils.hasText(properties.getGroup())
                ? properties.getGroup() : nacosDiscoveryProperties.getGroup();
        String separator = properties.getSeparator() == null ? "::" : properties.getSeparator();

        List<MultiNacosDiscoveryClient.NamespaceTarget> targets = new ArrayList<>(namespaces.size());
        for (Map.Entry<String, String> entry : namespaces.entrySet()) {
            String alias = entry.getKey() == null ? "" : entry.getKey().trim();
            String namespaceId = entry.getValue() == null ? "" : entry.getValue().trim();

            // 复用当前 profile 的 server-addr / 用户名 / 密码 / accessKey 等配置，只替换 namespace
            Properties nacosProperties = buildNacosProperties(nacosDiscoveryProperties, namespaceId);
            NamingService namingService = NamingFactory.createNamingService(nacosProperties);
            targets.add(new MultiNacosDiscoveryClient.NamespaceTarget(alias, namespaceId, namingService));
            log.info("已加载 Nacos namespace 监控目标: alias=[{}], namespaceId=[{}], serverAddr=[{}], group=[{}]",
                    alias, namespaceId, nacosDiscoveryProperties.getServerAddr(), group);
        }
        return new MultiNacosDiscoveryClient(targets, group, separator);
    }

    /**
     * 手动构造 nacos-client 所需 Properties。
     * 注意不能复制 NacosDiscoveryProperties 后调用 getNacosProperties()：
     * 其内部依赖 @Autowired 的 environment 字段做 enrich，直接 new + BeanUtils.copyProperties 得到的对象
     * environment 为 null，会抛 NullPointerException。
     */
    private Properties buildNacosProperties(NacosDiscoveryProperties base, String namespaceId) {
        Properties props = new Properties();
        putIfHasText(props, PropertyKeyConst.SERVER_ADDR, base.getServerAddr());
        putIfHasText(props, PropertyKeyConst.NAMESPACE, namespaceId);
        putIfHasText(props, PropertyKeyConst.USERNAME, base.getUsername());
        putIfHasText(props, PropertyKeyConst.PASSWORD, base.getPassword());
        putIfHasText(props, PropertyKeyConst.ACCESS_KEY, base.getAccessKey());
        putIfHasText(props, PropertyKeyConst.SECRET_KEY, base.getSecretKey());
        putIfHasText(props, PropertyKeyConst.CLUSTER_NAME, base.getClusterName());
        putIfHasText(props, PropertyKeyConst.NAMING_LOAD_CACHE_AT_START, base.getNamingLoadCacheAtStart());

        // endpoint 形如 host:port
        String endpoint = base.getEndpoint();
        if (StringUtils.hasText(endpoint)) {
            if (endpoint.contains(":")) {
                int index = endpoint.indexOf(":");
                putIfHasText(props, PropertyKeyConst.ENDPOINT, endpoint.substring(0, index));
                putIfHasText(props, PropertyKeyConst.ENDPOINT_PORT, endpoint.substring(index + 1));
            } else {
                putIfHasText(props, PropertyKeyConst.ENDPOINT, endpoint);
            }
        }
        return props;
    }

    private void putIfHasText(Properties props, String key, String value) {
        if (StringUtils.hasText(value)) {
            props.setProperty(key, value.trim());
        }
    }

    /**
     * 多 namespace 客户端持有器，随容器关闭释放 Nacos NamingService
     */
    public static class MultiNacosDiscoveryHolder implements DisposableBean {

        private final MultiNacosDiscoveryClient client;

        public MultiNacosDiscoveryHolder(MultiNacosDiscoveryClient client) {
            this.client = client;
        }

        public MultiNacosDiscoveryClient getClient() {
            return client;
        }

        @Override
        public void destroy() {
            client.destroy();
        }
    }
}