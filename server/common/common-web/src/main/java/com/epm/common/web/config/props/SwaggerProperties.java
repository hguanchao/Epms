package com.epm.common.web.config.props;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Swagger Properties属性类
 */
@Data
@ConfigurationProperties("swagger")
public class SwaggerProperties {

    /**
     * 标题
     */
    private String title = "员工试用期转正系统接口文档";

    /**
     * 描述
     */
    private String description = "员工试用期转正系统接口文档";

    /**
     * 版本
     */
    private String version = "1.0.0";

    /**
     * 许可证
     */
    private String license = "Apache 2.0";

    /**
     * 许可证URL
     */
    private String licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0.html";

    /**
     * 联系人信息
     */
    private Contact contact = new Contact();

    @Data
    public static class Contact {
        /**
         * 联系人
         */
        private String name = "EPM";
        /**
         * 联系人url
         *
         * <p>默认留空：接口文档在免登录白名单里，默认值会被外部读到，不能带个人或内部信息。
         */
        private String url = "";
        /**
         * 联系人email
         */
        private String email = "";
    }
}