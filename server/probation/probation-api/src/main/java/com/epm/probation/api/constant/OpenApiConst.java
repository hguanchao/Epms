package com.epm.probation.api.constant;

/**
 * 开放接口常量
 *
 * <p>服务间调用的报文头与签名约定，网关与服务侧共用同一份定义【设计 8.1】：
 * {@code X-Sign = HMAC-SHA256(appSecret, appId + timestamp + nonce + rawBody)}。
 * 时间戳用**毫秒**，签名结果用**小写十六进制**，两者都要与基座侧核对一致。
 */
public final class OpenApiConst {

    /**
     * 应用标识
     */
    public static final String HEADER_APP_ID = "X-App-Id";

    /**
     * 请求时间戳，毫秒
     */
    public static final String HEADER_TIMESTAMP = "X-Timestamp";

    /**
     * 随机串，防重放
     */
    public static final String HEADER_NONCE = "X-Nonce";

    /**
     * 签名值，小写十六进制
     */
    public static final String HEADER_SIGN = "X-Sign";

    /**
     * 请求追踪号，仅用于日志串联，不做结果缓存
     */
    public static final String HEADER_REQUEST_ID = "X-Request-Id";

    /**
     * 签名算法
     */
    public static final String SIGN_ALGORITHM = "HmacSHA256";

    /**
     * nonce 缓存键前缀
     */
    public static final String NONCE_KEY_PREFIX = "epm:open:nonce:";

    /**
     * 基座字段字典单次同步条数上限
     *
     * <p>基座转正表单字段是有限小集合（实际几十个），上限只用于拦截误推的超大报文。
     */
    public static final int MAX_BASE_FIELD_COUNT = 500;

    /**
     * 基座字段字典开放接口根路径
     */
    public static final String BASE_FIELD_PATH = "/open/v1/base-fields";

    /**
     * 任职推送开放接口根路径
     */
    public static final String EMPLOYEE_PATH = "/open/v1/employee";

    /**
     * 转正状态回传开放接口根路径
     */
    public static final String FLOW_CALLBACK_PATH = "/open/v1/flow";

    /**
     * 转正校验开放接口根路径
     */
    public static final String REGULAR_CHECK_PATH = "/open/v1/regular-check";

    private OpenApiConst() {
    }
}
