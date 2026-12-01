import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef } from 'react'
import { fetchBulkJob, isTerminalBulkState } from '../api/bulkJobs'

const POLL_MS = 1500

export function useBulkJobPoll(jobId: string | null) {
  const queryClient = useQueryClient()
  const invalidatedFor = useRef<string | null>(null)

  const query = useQuery({
    queryKey: ['bulk-jobs', jobId],
    queryFn: () => fetchBulkJob(jobId!),
    enabled: Boolean(jobId),
    refetchInterval: (q) => {
      const state = q.state.data?.state
      if (!state || isTerminalBulkState(state)) return false
      return POLL_MS
    },
  })

  useEffect(() => {
    const data = query.data
    if (!data || !jobId) return
    if (!isTerminalBulkState(data.state)) return
    if (invalidatedFor.current === jobId) return
    invalidatedFor.current = jobId
    void queryClient.invalidateQueries({ queryKey: ['products'] })
  }, [query.data, jobId, queryClient])

  return query
}
