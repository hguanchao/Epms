import { deleteReq, get, post, put } from './request'
import type { SystemPage } from './system'

/** 二级分类（指标/模板共用结构） */
export interface CategoryVO {
  id: string
  parentId: string
  categoryName: string
  level: number
  sortNo: number
  status?: number
  children?: CategoryVO[]
}

export interface CategoryDTO {
  id?: number
  parentId?: number
  categoryName?: string
  sortNo?: number
}

/** 打分条件 */
export interface MetricCondVO {
  condSeq: number
  metricCode: string
  metricName: string
  operator: string
  operatorSymbol: string
  thresholdNum: number | null
  thresholdText: string
}

/** 打分规则 */
export interface MetricRuleVO {
  ruleSeq: number
  satisfyMode: string
  satisfyModeName: string
  score: number
  standardText: string
  conds: MetricCondVO[]
}

export interface MetricCondDTO {
  condSeq?: number
  metricCode: string
  operator: string
  thresholdNum?: number | null
  thresholdText?: string
}

export interface MetricRuleDTO {
  ruleSeq?: number
  satisfyMode: string
  score: number
  conds: MetricCondDTO[]
}

export interface MetricVO {
  id: number
  configKey: string
  version: number
  categoryId: number
  categoryName: string
  metricType: string
  metricTypeName: string
  metricName: string
  metricDesc: string
  improvementSuggestion: string
  scoreCap: number
  status: number
  refCount: number
  rules: MetricRuleVO[]
  updateTime: string
}

export interface MetricDTO {
  id?: number
  categoryId?: number
  metricType?: string
  metricName?: string
  metricDesc?: string
  improvementSuggestion?: string
  rules?: MetricRuleDTO[]
}

export interface MetricQuery {
  current?: number
  size?: number
  categoryId?: number
  metricType?: string
  metricName?: string
  status?: number
}

export function pageMetrics(query: MetricQuery): Promise<SystemPage<MetricVO>> {
  return get('/config/metrics', query)
}

export function fetchMetric(id: number): Promise<MetricVO> {
  return get(`/config/metrics/${id}`)
}

export function createMetric(body: MetricDTO): Promise<string> {
  return post('/config/metrics', body)
}

export function updateMetric(id: number, body: MetricDTO): Promise<string> {
  return put(`/config/metrics/${id}`, body)
}

export function updateMetricStatus(id: number, status: number): Promise<string> {
  return put(`/config/metrics/${id}/status?status=${status}`)
}

export function deleteMetrics(ids: number[]): Promise<string> {
  return deleteReq('/config/metrics', { ids: ids.join(',') })
}

/* ---------------- 指标分类 ---------------- */

export function listMetricCategories(): Promise<CategoryVO[]> {
  return get('/config/metric-categories')
}

export function saveMetricCategory(body: CategoryDTO): Promise<string> {
  return body.id ? put('/config/metric-categories', body) : post('/config/metric-categories', body)
}

export function deleteMetricCategory(id: number): Promise<string> {
  return deleteReq('/config/metric-categories', { ids: id })
}

/* ---------------- 模板 ---------------- */

export interface TemplateNodeVO {
  nodeType: string
  nodeTypeName: string
  executorType: string
  executorTypeName: string
  executorId: string
  executorName: string
  notifyTargets: string[]
  notifyTargetNames: string[]
  sortNo: number
}

export interface TemplateMetricVO {
  metricId: number
  metricConfigKey: string
  metricVersion: number
  categoryId: number
  categoryName: string
  metricName: string
  metricDesc: string
  metricType: string
  metricTypeName: string
  standardText: string
  scoreCap: number
  weight: number
  sortNo: number
}

export interface TemplateVO {
  id: number
  configKey: string
  version: number
  templateCode: string
  categoryId: number
  categoryName: string
  templateName: string
  description: string
  status: number
  refCount: number
  weightTotal: number
  nodes: TemplateNodeVO[]
  metrics: TemplateMetricVO[]
  updateTime: string
}

export interface TemplateQuery {
  current?: number
  size?: number
  categoryId?: number
  templateName?: string
  status?: number
}

export function pageTemplates(query: TemplateQuery): Promise<SystemPage<TemplateVO>> {
  return get('/config/templates', query)
}

export function fetchTemplate(id: number): Promise<TemplateVO> {
  return get(`/config/templates/${id}`)
}

export function updateTemplateStatus(id: number, status: number): Promise<string> {
  return put(`/config/templates/${id}/status?status=${status}`)
}

export function deleteTemplates(ids: number[]): Promise<string> {
  return deleteReq('/config/templates', { ids: ids.join(',') })
}

export function listTemplateCategories(): Promise<CategoryVO[]> {
  return get('/config/template-categories')
}

export function saveTemplateCategory(body: CategoryDTO): Promise<string> {
  return body.id ? put('/config/template-categories', body) : post('/config/template-categories', body)
}

export function deleteTemplateCategory(id: number): Promise<string> {
  return deleteReq('/config/template-categories', { ids: id })
}

/* ---------------- 方案 ---------------- */

export interface SchemeScopeVO {
  scopeType: string
  scopeTypeName: string
  values: string[]
  valueNames: string[]
}

export interface SchemeNodeTimeVO {
  nodeType: string
  nodeTypeName: string
  offsetBase: number
  startOffset: number
  endOffset: number
  remindEnabled: number
}

export interface SchemeStandardCondVO {
  condSeq: number
  metricCode: string
  metricName: string
  operator: string
  operatorSymbol: string
  thresholdNum: number | null
  thresholdText: string
}

export interface SchemeStandardVO {
  id: number
  seqNo: number
  satisfyMode: string
  satisfyModeName: string
  standardText: string
  conds: SchemeStandardCondVO[]
}

export interface SchemeValueMapVO {
  metricCode: string
  metricName: string
  baseFieldKey: string
  baseFieldName: string
  sortNo: number
}

export interface SchemeVO {
  id: number
  configKey: string
  version: number
  schemeCode: string
  schemeName: string
  description: string
  schemeType: string
  schemeTypeName: string
  priority: number
  status: number
  applyDays: number
  passMonths: number
  navigatorMode: string
  navigatorModeName: string
  navigatorType: string
  navigatorTypeName: string
  navigatorId: string
  navigatorName: string
  assessEnabled: number
  templateId: number
  templateName: string
  aiEvalEnabled: number
  refCount: number
  scopes: SchemeScopeVO[]
  nodeTimes: SchemeNodeTimeVO[]
  standards: SchemeStandardVO[]
  valueMaps: SchemeValueMapVO[]
  updateTime: string
}

export interface SchemeQuery {
  current?: number
  size?: number
  schemeName?: string
  schemeType?: string
  status?: number
}

export function pageSchemes(query: SchemeQuery): Promise<SystemPage<SchemeVO>> {
  return get('/config/schemes', query)
}

export function fetchScheme(id: number): Promise<SchemeVO> {
  return get(`/config/schemes/${id}`)
}

export function updateSchemeStatus(id: number, status: number): Promise<string> {
  return put(`/config/schemes/${id}/status?status=${status}`)
}

export function deleteSchemes(ids: number[]): Promise<string> {
  return deleteReq('/config/schemes', { ids: ids.join(',') })
}
