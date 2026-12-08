import { get, post } from './request'

export interface AppNodeVO {
  id: number
  nodeTypeName: string
  seqNo: number
  executorTypeName: string
  executorId: string
  executorName: string
  startDate: string
  endDate: string
  statusName: string
  completeTime: string
  completeModeName: string
  canConfirm: boolean
}

export interface AppItemVO {
  id: number
  /** ItemTypeEnum：MENTOR_PLAN / ASSESSMENT / STORE_STUDY */
  itemType: string
  itemTypeName: string
  itemStatusName: string
  startDate: string
  endDate: string
  executorNames: string[]
  nodes: AppNodeVO[]
}

export interface MyProbationVO {
  dataId: string
  empId: string
  empName: string
  probationStatusName: string
  flowStatusName: string
  schemeTypeName: string
  schemeName: string
  expectedRegularDate: string
  applyDays: number | null
  tip: string
  tabs: string[]
  defaultTab: string
  items: AppItemVO[]
  standards: MyStandardVO[]
}

export interface MyStandardVO {
  seqNo: number
  standardText: string
  achieveStatusName: string
  achieved: boolean
}

export interface AssessmentMetricVO {
  metricName: string
  metricValue: string
  achieved: string
}

export interface AssessmentProjectVO {
  projectName: string
  weight: string
  metrics: AssessmentMetricVO[]
}

export interface NodeRecordVO {
  nodeTypeName: string
  actionTypeName: string
  operatorName: string
  operateTime: string
  remark: string
}

export interface AssessmentVO {
  dataId: string
  title: string
  currentNodeName: string
  completed: boolean
  finalScore: string
  schemeTypeName: string
  nodes: AppNodeVO[]
  projects: AssessmentProjectVO[]
  records: NodeRecordVO[]
}

export function fetchMyProbation(): Promise<MyProbationVO> {
  return get('/app/v1/my-probation')
}

export function fetchMyItems(): Promise<AppItemVO[]> {
  return get('/app/v1/my-probation/items')
}

export function fetchAssessment(dataId: string): Promise<AssessmentVO> {
  return get(`/app/v1/assessment/${dataId}`)
}

export function confirmNode(dataId: string, nodeId: number, remark?: string): Promise<string> {
  return post(`/app/v1/assessment/${dataId}/nodes/${nodeId}/confirm?remark=${encodeURIComponent(remark || '')}`)
}
