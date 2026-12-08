import { defineStore } from 'pinia'
import { post } from '@/api/request'

/** 与后端 AuthInfo / AuthPerm 对齐的登录契约 */
export interface AuthInfo {
  userId: number
  tenantId?: string
  account: string
  nickname?: string
  avatar?: string
  isSuper?: number
  tokenHeader: string
  tokenPrefix: string
  accessToken: string
  permissions: AuthPerm[]
}

export interface AuthPerm {
  name?: string
  type?: number
  perms?: string
  path?: string
  isShow?: number
  sort?: number
}

/** 前端路由表认识的路径：菜单树里未知 path 过滤掉，避免渲染成死链接 */
const KNOWN_PATHS = ['/', '/exports', '/departments', '/metric-details', '/batch-ops', '/notifications', '/system', '/config']

const STORAGE_KEY = 'epms.session'

export const useSessionStore = defineStore('session', {
  state: () => ({
    userId: '' as number | string,
    account: '',
    nickname: '',
    isSuper: 0,
    tokenHeader: 'Authorization',
    tokenPrefix: '',
    accessToken: '',
    permissions: [] as AuthPerm[],
  }),
  getters: {
    authenticated: (state) => !!state.accessToken,
    menuItems: (state) => {
      const mapped = state.permissions
        .filter((p) => p.type !== 2 && p.isShow === 1 && p.path && KNOWN_PATHS.includes(p.path))
        .sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0))
        .map((p) => ({ label: p.name || p.path || '', path: p.path as string }))
      return mapped.length ? mapped : null
    },
  },
  actions: {
    /**
     * 登录
     *
     * @param captchaCode 图形验证码，登录必填；后端从请求头 Captcha-Code 取码按客户端 IP 比对
     */
    async login(account: string, password: string, captchaCode: string) {
      const info = await post<AuthInfo>(
        '/auth/login',
        { grantType: 'captcha', account, password },
        { 'Captcha-Code': captchaCode },
      )
      this.apply(info)
    },
    async logout() {
      try {
        await post('/auth/logout')
      } catch {
        // 退出接口失败不阻断本地清理
      }
      this.clear()
    },
    apply(info: AuthInfo) {
      this.userId = info.userId
      this.account = info.account
      this.nickname = info.nickname || info.account
      this.isSuper = info.isSuper ?? 0
      this.tokenHeader = info.tokenHeader || 'Authorization'
      this.tokenPrefix = info.tokenPrefix || ''
      this.accessToken = info.accessToken
      this.permissions = info.permissions || []
      this.persist()
    },
    persist() {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          userId: this.userId,
          account: this.account,
          nickname: this.nickname,
          isSuper: this.isSuper,
          tokenHeader: this.tokenHeader,
          tokenPrefix: this.tokenPrefix,
          accessToken: this.accessToken,
          permissions: this.permissions,
        }),
      )
    },
    restore() {
      const raw = localStorage.getItem(STORAGE_KEY)
      if (!raw) {
        return
      }
      try {
        Object.assign(this.$state, JSON.parse(raw))
      } catch {
        localStorage.removeItem(STORAGE_KEY)
      }
    },
    clear() {
      localStorage.removeItem(STORAGE_KEY)
      this.$reset()
    },
    hasPerm(code: string): boolean {
      return (
        this.isSuper === 1 || this.permissions.some((item) => item.perms === code)
      )
    },
  },
})
