import { get, post, put } from './request'

export interface MetricAdjustItem {
  metricCode: string
  metricName: string
  dataType: number
  dataTypeName: string
  unit: string
  fetchMode: string
  currentValue: string
  editable: boolean
  tags: string[]
  options: string[]
}

export interface MetricAdjustGroup {
  sourceType: number
  sourceTypeName: string
  items: MetricAdjustItem[]
}

export interface MetricAdjustVO {
  editable: boolean
  editableReason: string
  matchTime: string
  groups: MetricAdjustGroup[]
}

export interface BatchAdjustResult {
  total: number
  success: number
  failures: { dataId: string; reason: string }[]
}

export function fetchAdjustments(dataId: string): Promise<MetricAdjustVO> {
  return get(`/admin/v1/probation/employees/${dataId}/adjustments`)
}

export function saveAdjustments(
  dataId: string,
  reason: string,
  items: { metricCode: string; value: string }[],
): Promise<boolean> {
  return put(`/admin/v1/probation/employees/${dataId}/adjustments`, { reason, items })
}

export function batchRematch(dataIds: string[]): Promise<BatchAdjustResult> {
  return post('/admin/v1/probation/employees/batch/rematch', { dataIds })
}

export function batchAssign(dataIds: string[], schemeId: number): Promise<BatchAdjustResult> {
  return post('/admin/v1/probation/employees/batch/assign', { dataIds, schemeId })
}
