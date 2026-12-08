import { get, post } from './request'

export interface NotifyLogVO {
  id: number
  dataId: string
  notifyType: number
  notifyTypeName: string
  bizDate: string
  receiverId: string
  receiverName: string
  channel: string
  content: string
  status: number
  statusName: string
  failReason: string
  retryCount: number
  nextRetryTime: string
  sendTime: string
  retryable: boolean
}

export interface NotifyLogQuery {
  notifyType?: number
  status?: number
  receiverId?: string
  receiverName?: string
  bizDateFrom?: string
  bizDateTo?: string
  pageNo?: number
  pageSize?: number
}

export interface NotifyLogPage {
  records: NotifyLogVO[]
  total: number
  current: number
  size: number
}

export function fetchNotifyLogs(query: NotifyLogQuery): Promise<NotifyLogPage> {
  return get('/admin/v1/probation/notify-logs', query)
}

export function retryNotifyLog(id: number): Promise<boolean> {
  return post(`/admin/v1/probation/notify-logs/${id}/retry`)
}
