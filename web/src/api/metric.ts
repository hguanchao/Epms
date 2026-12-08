import { get } from './request'

export interface MetricColumn {
  metricCode: string
  metricName: string
  dataType: number
  unit: string
}

export interface MetricDetailRow {
  dataId: string
  empName: string
  deptName: string
  expectedRegularDate: string
  flowStatus: number
  verifyStatus: number
  values: Record<string, string | null>
}

export interface MetricDetailPage {
  columns: MetricColumn[]
  rows: MetricDetailRow[]
  total: number
  pageNo: number
  pageSize: number
}

export interface MetricDetailQuery {
  schemeId: number
  pageNo?: number
  pageSize?: number
  tab?: number
  keyword?: string
  deptId?: string
  deptCategory?: string
  expectedFrom?: string
  expectedTo?: string
  flowStatuses?: number[]
  verifyStatuses?: number[]
  aiResults?: number[]
}

export function fetchMetricColumns(schemeId: number): Promise<MetricColumn[]> {
  return get('/admin/v1/probation/metric-details/columns', { schemeId })
}

export function fetchMetricDetailPage(params: MetricDetailQuery): Promise<MetricDetailPage> {
  return get('/admin/v1/probation/metric-details', params)
}
