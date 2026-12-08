/**
 * 网关是 discovery locator 模式：路径首段必须是服务名，网关 StripPrefix=1 去掉后再转发。
 * 前端统一以 /api 开头，这里按业务域改写成服务名段：
 *   /api/auth/**        -> /epms-auth/**        （登录、退出、验证码）
 *   /api/**             -> /epms-probation/**   （其余全部试用期接口）
 * 顺序不能反：/api/auth 必须写在 /api 前面，否则会被通配规则先匹配。
 * 生产 Nginx 需保持同样的两段改写规则。
 */
declare const _default: import("vite").UserConfig;
export default _default;
