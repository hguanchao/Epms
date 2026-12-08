import { get, post } from './request'

export interface ExportTaskVO {
  taskNo: string
  status: number
  fileName: string
  fileUrl: string
  failReason: string
  finishTime: string
  expireTime: string
}

export type ExportType = 'EMPLOYEE_LIST' | 'DEPARTMENT_STATS' | 'ASSESSMENT_DETAIL'

export function createExport(exportType: ExportType, query: object): Promise<string> {
  return post('/admin/v1/probation/employees/export', {
    exportType,
    requestId: crypto.randomUUID(),
    query,
  })
}

export function fetchExportTask(taskNo: string): Promise<ExportTaskVO> {
  return get(`/admin/v1/probation/exports/${taskNo}`)
}

/** 文件下载走浏览器直连，沿用 Vite 代理或生产同源路径 */
export function exportDownloadUrl(taskNo: string): string {
  return `${import.meta.env.VITE_API_BASE}/admin/v1/probation/exports/${taskNo}/download`
}
