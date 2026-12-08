import { get } from './request'

export interface SchemeOption {
  id: number
  schemeName: string
  schemeType: number
  status: number
}

/** 管理端方案下拉：只取启用中的方案（需求 5.1「指定方案」口径） */
export function fetchEnabledSchemes(): Promise<SchemeOption[]> {
  return get('/config/schemes', { current: 1, size: 200, status: 1 }).then((page) => {
    const body = page as { records?: SchemeOption[] }
    return body.records || []
  })
}
