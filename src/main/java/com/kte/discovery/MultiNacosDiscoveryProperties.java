package com.kte.discovery;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 多 Nacos namespace 聚合监控配置。
 *
 * @author kte
 */
@ConfigurationProperties(prefix = "kte.discovery.nacos")
public class MultiNacosDiscoveryProperties {

    /**
     * 是否启用多 namespace 聚合发现，默认启用
     */
    private boolean enabled = true;

    /**
     * 服务名与 namespace 别名之间的分隔符，默认 "::"
     */
    private String separator = "::";

    /**
     * Nacos 分组，为空时取 spring.cloud.nacos.discovery.group 的值
     */
    private String group;

    /**
     * 需要聚合监控的 Nacos namespace：key 为展示别名（作为服务名前缀），value 为 namespaceId。
     * value 为空字符串表示 public 命名空间。
     * 不配置时只使用当前 profile 的 spring.cloud.nacos.discovery.namespace，行为与原项目一致。
     */
    private Map<String, String> namespaces = new LinkedHashMap<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getSeparator() {
        return separator;
    }

    public void setSeparator(String separator) {
        this.separator = separator;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public Map<String, String> getNamespaces() {
        return namespaces;
    }

    public void setNamespaces(Map<String, String> namespaces) {
        this.namespaces = namespaces;
    }
}