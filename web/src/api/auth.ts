import { get } from './request'

/**
 * 获取图形验证码
 *
 * 后端以客户端 IP 为 key 存 Redis（3 分钟有效），校验时从请求头 Captcha-Code 取码；
 * 返回值是 EasyCaptcha 生成的完整 data URI，可直接作为 img src。
 */
export function fetchGraphicsCaptcha(): Promise<string> {
  // 网关按服务名路由：认证服务统一带 auth 段，Vite/Nginx 改写成 /epms-auth/**
  return get('/auth/1/captcha').then((data) => {
    const body = data as { captcha?: string }
    const image = body?.captcha || ''
    return image.startsWith('data:') ? image : `data:image/png;base64,${image}`
  })
}
