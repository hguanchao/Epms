import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useSessionStore } from '@/stores/session'

/**
 * 统一请求封装
 *
 * - 非 200 业务码整体 reject，message 由全局错误码表约束（设计 5.4）；
 * - 60001/60002 是导出链路专属提示，前端只透出不改写；
 * - 令牌头与前缀以登录返回的 AuthInfo 为准，不写死 Authorization；
 * - 非幂等动作统一携带 X-Request-Id（24h 幂等，见 ADR-07/接口契约）。
 */
const instance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE,
  timeout: 15000,
})

instance.interceptors.request.use((config) => {
  const session = useSessionStore()
  if (session.accessToken) {
    const prefix = session.tokenPrefix
      ? session.tokenPrefix.endsWith(' ')
        ? session.tokenPrefix
        : session.tokenPrefix + ' '
      : ''
    config.headers[session.tokenHeader] = prefix + session.accessToken
  }
  config.headers['X-Request-Id'] = crypto.randomUUID()
  return config
})

instance.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 200) {
        notify(body.code, body.message)
        return Promise.reject(body)
      }
      return body.data
    }
    return body
  },
  (error) => {
    if (error.response?.status === 401) {
      useSessionStore().clear()
      if (!location.pathname.startsWith('/login')) {
        location.href = '/login'
      }
    }
    notify(error.response?.data?.code, error.response?.data?.message || error.message)
    return Promise.reject(error)
  },
)

function notify(code: number | undefined, message: string | undefined) {
  const text = message || '请求失败'
  if (code === 60001) {
    ElMessage.error(text)
  } else if (code === 60002) {
    ElMessage.warning(text)
  } else {
    ElMessage.error(text)
  }
}

export function get<T>(url: string, params?: object): Promise<T> {
  return instance.get(url, { params }) as Promise<T>
}

export function post<T>(url: string, data?: object, headers?: Record<string, string>): Promise<T> {
  return instance.post(url, data, { headers }) as Promise<T>
}

export function put<T>(url: string, data?: object): Promise<T> {
  return instance.put(url, data) as Promise<T>
}

export function deleteReq<T>(url: string, params?: object): Promise<T> {
  return instance.delete(url, { params }) as Promise<T>
}
