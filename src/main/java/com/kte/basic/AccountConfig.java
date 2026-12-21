package com.kte.basic;

import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

/**
 * @author EalenXie create on 2021/3/24 10:03
 * SpringBootAdmin 监控账号信息配置
 */
@Configuration
public class AccountConfig {

    /**
     * Map的key为账号username,密码信息在Account中
     */
    private final Map<String, Account> accounts = new HashMap<>();

    public Map<String, Account> getAccounts() {
        return accounts;
    }


    @PostConstruct
    public void init() {
        Account ealenxie = new Account("ealenxie123", "user");
        Account baidan = new Account("baidan123", "user");
        Account qiukunyu = new Account("qiukunyu123", "user");
        accounts.put("ealenxie", ealenxie);
        accounts.put("baidan", baidan);
        accounts.put("qiukunyu", qiukunyu);
    }
}
