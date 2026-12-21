package com.kte.basic;

/**
 * @author EalenXie create on 2021/3/24 10:03
 * 账号密码角色配置
 */
public class Account {
    /**
     * 密码
     */
    private String password;
    /**
     * 角色
     */
    private String roles;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRoles() {
        return roles;
    }

    public void setRoles(String roles) {
        this.roles = roles;
    }

    public Account() {
    }

    public Account(String password, String roles) {
        this.password = password;
        this.roles = roles;
    }


}