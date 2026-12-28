<template>
  <div class="operation-logs animate-fade-in-up">
    <page-header title="系统操作日志" subtitle="记录后台管理人员的关键操作行为，用于审计与追踪" />

    <div class="border border-[#e7ebf0] rounded-[10px] p-5 bg-white shadow-[0_10px_26px_rgba(15,23,42,0.03)]">
      <div class="flex items-center gap-3 mb-5">
        <div class="relative flex-1 max-w-[320px]">
          <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground" />
          <Input
            v-model="search"
            placeholder="搜索模块、操作、接口、错误信息"
            class="pl-9"
            @keyup.enter="loadLogs(1)"
          />
        </div>
        <Button @click="loadLogs(1)">查询</Button>
        <Button variant="outline" @click="exportCurrentPage">
          <Download class="w-4 h-4 mr-1.5" />
          导出当前页
        </Button>
      </div>

      <div v-if="loading" class="flex items-center justify-center py-20 text-muted-foreground">
        <Loader2 class="w-6 h-6 animate-spin mr-2" />加载中...
      </div>
      <div v-else>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead class="w-[70px]">序号</TableHead>
              <TableHead class="w-[100px]">用户ID</TableHead>
              <TableHead class="w-[140px]">模块</TableHead>
              <TableHead class="w-[160px]">操作行为</TableHead>
              <TableHead class="min-w-[260px]">请求</TableHead>
              <TableHead class="w-[100px] text-center">状态</TableHead>
              <TableHead class="w-[150px]">IP地址</TableHead>
              <TableHead class="min-w-[220px]">错误信息</TableHead>
              <TableHead class="w-[180px]">操作时间</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="(row, index) in logs" :key="index">
              <TableCell>{{ (pageNo - 1) * pageSize + index + 1 }}</TableCell>
              <TableCell>{{ row.user_id || '-' }}</TableCell>
              <TableCell>{{ row.module }}</TableCell>
              <TableCell>{{ row.operation }}</TableCell>
              <TableCell>
                <span class="inline-flex min-w-[52px] mr-2 text-[#16a34a] font-bold">{{ row.request_method || '-' }}</span>
                <span class="text-[#4b5563]">{{ row.request_uri || '-' }}</span>
              </TableCell>
              <TableCell class="text-center">
                <Badge :variant="row.status === 1 ? 'default' : 'destructive'">
                  {{ row.status === 1 ? '成功' : '失败' }}
                </Badge>
              </TableCell>
              <TableCell>{{ row.ip_address }}</TableCell>
              <TableCell>{{ row.error_message || '-' }}</TableCell>
              <TableCell>{{ row.gmt_create }}</TableCell>
            </TableRow>
            <TableRow v-if="!logs.length">
              <TableCell colspan="9" class="h-32 text-center text-muted-foreground">暂无日志记录</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </div>

      <div class="flex items-center justify-end gap-3 mt-5">
        <Select :model-value="pageSize" @update:model-value="handleSizeChange">
          <SelectTrigger class="w-[100px]">
            <SelectValue placeholder="10条/页" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem :value="10">10条/页</SelectItem>
            <SelectItem :value="20">20条/页</SelectItem>
            <SelectItem :value="50">50条/页</SelectItem>
          </SelectContent>
        </Select>
        <Pagination v-if="total > 0" :page="pageNo" :total="total" :items-per-page="pageSize" @update:page="loadLogs">
          <PaginationContent>
            <PaginationPrevious />
            <template v-for="(page, idx) in visiblePages" :key="idx">
              <PaginationEllipsis v-if="page === '...'" />
              <PaginationItem v-else :value="Number(page)" :is-active="Number(page) === pageNo">
                {{ page }}
              </PaginationItem>
            </template>
            <PaginationNext />
          </PaginationContent>
        </Pagination>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Search, Download, Loader2 } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import PageHeader from '@/components/PageHeader.vue'
import { adminContentApi, type OperationLogInfo } from '@/api/content'
import { Input } from '@/components/ui/input'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationPrevious,
  PaginationNext,
  PaginationEllipsis,
} from '@/components/ui/pagination'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'

const loading = ref(false)
const search = ref('')
const logs = ref<OperationLogInfo[]>([])
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)

const loadLogs = async (nextPage = pageNo.value) => {
  loading.value = true
  try {
    const result = await adminContentApi.operationLogs({
      page_no: nextPage,
      page_size: pageSize.value,
      keyword: search.value.trim() || undefined,
    })
    logs.value = result.items
    pageNo.value = result.page_no
    pageSize.value = result.page_size
    total.value = result.total
  } finally {
    loading.value = false
  }
}

const handleSizeChange = (val: unknown) => {
  pageSize.value = Number(val)
  pageNo.value = 1
  loadLogs(1)
}

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))

const visiblePages = computed(() => {
  const t = totalPages.value
  const current = pageNo.value
  const range: (number | string)[] = []

  if (t <= 7) {
    for (let i = 1; i <= t; i++) range.push(i)
    return range
  }

  range.push(1)

  if (current - 1 > 2) range.push('...')

  const start = Math.max(2, current - 1)
  const end = Math.min(t - 1, current + 1)
  for (let i = start; i <= end; i++) range.push(i)

  if (current + 1 < t - 1) range.push('...')

  range.push(t)

  return range
})

const escapeCsvCell = (value: unknown) => {
  const text = String(value ?? '')
  return /[",\n\r]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text
}

const exportCurrentPage = () => {
  if (!logs.value.length) {
    toast.warning('当前没有可导出的日志')
    return
  }
  const headers = ['用户ID', '模块', '操作行为', '请求方法', '请求地址', '状态', 'IP地址', '错误信息', '操作时间']
  const rows = logs.value.map((row) => [
    row.user_id || '',
    row.module || '',
    row.operation || '',
    row.request_method || '',
    row.request_uri || '',
    row.status === 1 ? '成功' : '失败',
    row.ip_address || '',
    row.error_message || '',
    row.gmt_create || '',
  ])
  const csv = [headers, ...rows].map((row) => row.map(escapeCsvCell).join(',')).join('\n')
  const blob = new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8;' })
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `operation-logs-${new Date().toISOString().slice(0, 10)}.csv`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
  toast.success('当前页日志已导出')
}

onMounted(() => loadLogs(1))
</script>
