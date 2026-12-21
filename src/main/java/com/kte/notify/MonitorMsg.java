package com.kte.notify;

/**
 * Created by EalenXie on 2021/11/26 11:34
 */
public class MonitorMsg {

    /**
     * 消息title
     */
    private String title;
    /**
     * 脸部emoji
     */
    private String faceEmoji;
    /**
     * 颜色
     */
    private String color;
    /**
     * 消息@人
     */
    private String atPerson;
    /**
     * 服务名
     */
    private String serviceName;
    /**
     * 服务emoji
     */
    private String serviceEmoji;
    /**
     * 实例Id
     */
    private String instanceId;
    /**
     * 实例Id emoji
     */
    private String idEmoji;
    /**
     * 时间
     */
    private String time;
    /**
     * 时间emoji
     */
    private String timeEmoji;
    /**
     * 服务状态
     */
    private String status;
    /**
     * 服务状态 emoji
     */
    private String statusEmoji;
    /**
     * 提示信息
     */
    private String message;
    /**
     * content-path
     */
    private String contextPath;

    private String healthUrl;

    /**
     * 命名空间
     */
    private String namespace;

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public String getHealthUrl() {
        return healthUrl;
    }

    public void setHealthUrl(String healthUrl) {
        this.healthUrl = healthUrl;
    }

    @Override
    @SuppressWarnings("all")
    public String toString() {
        String result = "#### 服务状态发布 : \n\n";
        if (atPerson != null && !atPerson.trim().equals("")) {
            result += "<font color='" + color + "'>通知" + faceEmoji + " : " + atPerson + "</font>\n\n";
        }
        String substring = healthUrl.substring(healthUrl.indexOf("//") + 2);
        String host = String.format("[%s](%s)", substring.substring(0, substring.indexOf("/")), healthUrl);
        String name = contextPath != null ? String.format("[%s](%s/applications/%s) ", serviceName, contextPath, serviceName) : serviceName;
        String details = contextPath != null ? String.format("[%s](%s/instances/%s/details) ", instanceId, contextPath, instanceId) : instanceId;
        String namespaceLine = (namespace != null && !namespace.trim().isEmpty())
                ? "<font color='#330066'>命名空间\uD83C\uDF10 : " + namespace + "</font>\n\n" : "";
        return result + namespaceLine +
                "<font color='#330066'>服务" + serviceEmoji + " : " + name + "</font>\n\n" +
                "<font color='#36454f'>实例" + idEmoji + " : " + details + "</font>" + "\n\n" +
                "<font color='#36454f'>主机\uD83D\uDCDD" + " : " + host + "</font>" + "\n\n" +
                "<font color='#336666'>时间" + timeEmoji + " : " + time + "</font>\n\n" +
                "<font color='" + color + "'>状态" + statusEmoji + " : " + status + "</font>\n\n" +
                message;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }
    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getFaceEmoji() {
        return faceEmoji;
    }

    public void setFaceEmoji(String faceEmoji) {
        this.faceEmoji = faceEmoji;
    }

    public String getAtPerson() {
        return atPerson;
    }

    public void setAtPerson(String atPerson) {
        this.atPerson = atPerson;
    }

    public String getServiceEmoji() {
        return serviceEmoji;
    }

    public void setServiceEmoji(String serviceEmoji) {
        this.serviceEmoji = serviceEmoji;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(String instanceId) {
        this.instanceId = instanceId;
    }

    public String getIdEmoji() {
        return idEmoji;
    }

    public void setIdEmoji(String idEmoji) {
        this.idEmoji = idEmoji;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getTimeEmoji() {
        return timeEmoji;
    }

    public void setTimeEmoji(String timeEmoji) {
        this.timeEmoji = timeEmoji;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusEmoji() {
        return statusEmoji;
    }

    public void setStatusEmoji(String statusEmoji) {
        this.statusEmoji = statusEmoji;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getContextPath() {
        return contextPath;
    }

    public void setContextPath(String contextPath) {
        this.contextPath = contextPath;
    }
}
