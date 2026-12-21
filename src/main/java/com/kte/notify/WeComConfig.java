package com.kte.notify;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * 企业微信群机器人通知配置
 * 与钉钉通知互相独立，通过 enabled 开关切换：可只开钉钉、只开企微，或两个同时开启
 */
@Configuration
@ConfigurationProperties(WeComConfig.PREFIX)
public class WeComConfig {

    public static final String PREFIX = "we-com";

    /**
     * 是否启用企业微信通知（对应配置 we-com.enabled）
     */
    private boolean enabled = false;

    /**
     * 调用企业微信通知的开关（对应配置 we-com.start-up）
     */
    private boolean startUp;

    /**
     * 企业微信机器人 webhook 地址（不带 key 参数），默认官方地址
     */
    private String url = "https://qyapi.weixin.qq.com/cgi-bin/webhook/send";

    /**
     * 群机器人 webhook 的 key 参数
     */
    private String key;

    /**
     * 需要 @ 的成员 userid 列表（markdown 消息中拼成 <@userid>）
     */
    private List<String> atUserIds = new ArrayList<>();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isStartUp() {
        return startUp;
    }

    public void setStartUp(boolean startUp) {
        this.startUp = startUp;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public List<String> getAtUserIds() {
        return atUserIds;
    }

    public void setAtUserIds(List<String> atUserIds) {
        this.atUserIds = atUserIds;
    }
}
