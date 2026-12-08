import type { Directive } from 'vue'
import { useSessionStore } from '@/stores/session'

/**
 * 按钮级权限指令
 *
 * 用法：v-auth="'probation:export'"；isSuper=1 或 perms 包含该标识才保留元素，
 * 否则从 DOM 移除（比 v-if 的响应式开销更省，权限在会话期内不变）。
 */
export const vAuth: Directive<HTMLElement, string> = {
  mounted(el, binding) {
    const session = useSessionStore()
    if (!session.hasPerm(binding.value)) {
      el.parentNode?.removeChild(el)
    }
  },
}
