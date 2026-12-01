import { apiGet, apiSend } from './http'
import type {
  BulkJobEnqueueBody,
  BulkJobEnqueueResponse,
  BulkJobState,
  BulkJobStatus,
} from './bulkJobs.types'

export type {
  BulkFilterSnapshot,
  BulkJobEnqueueBody,
  BulkJobEnqueueResponse,
  BulkJobErrorSample,
  BulkJobState,
  BulkJobStatus,
} from './bulkJobs.types'

export function createBulkJob(body: BulkJobEnqueueBody): Promise<BulkJobEnqueueResponse> {
  return apiSend<BulkJobEnqueueResponse>('POST', '/api/bulk-jobs', body)
}

export function fetchBulkJob(id: string): Promise<BulkJobStatus> {
  return apiGet<BulkJobStatus>(`/api/bulk-jobs/${id}`)
}

export function isTerminalBulkState(state: BulkJobState): boolean {
  return state === 'COMPLETED' || state === 'FAILED'
}
