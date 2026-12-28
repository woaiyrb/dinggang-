<template>
  <div class="backup-container animate-fade-in-up">
    <page-header title="数据备份与恢复" subtitle="配置数据库与静态资源的自动备份策略，确保平台数据安全" />

    <div class="grid grid-cols-1 lg:grid-cols-[1fr_320px] xl:grid-cols-[1fr_360px] gap-6">
      <div class="min-w-0">
        <div class="flex items-center justify-between mb-4 mt-6">
          <div class="flex flex-wrap items-center gap-2">
            <h2 class="text-lg font-bold text-gray-900">备份记录</h2>
          </div>
          <div class="flex items-center gap-2">
            <Button
              class="h-[38px]"
              :disabled="loading"
              @click="createBackup"
            >
              <Play v-if="!loading" class="w-4 h-4 mr-1" />
              <Loader2 v-else class="w-4 h-4 mr-1 animate-spin" />
              立即执行全量备份
            </Button>
          </div>
        </div>

        <div class="bg-white border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-hidden">
          <div v-if="loading" class="flex items-center justify-center py-20 text-muted-foreground">
            <Loader2 class="w-6 h-6 animate-spin mr-2" />加载中...
          </div>
          <div v-else>
            <table class="w-full text-sm text-gray-700">
              <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
                <tr>
                  <th class="py-4 px-6 text-left w-[30%]">备份文件名称</th>
                  <th class="py-4 px-4 w-[15%]">文件大小</th>
                  <th class="py-4 px-4 w-[15%]">备份类型</th>
                  <th class="py-4 px-4 w-[25%]">备份时间</th>
                  <th class="py-4 px-4 w-[15%]">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in backups" :key="row.id" class="border-b hover:bg-[#f9fafb] transition-colors text-center">
                  <td class="py-4 px-6 text-left font-medium">{{ row.backup_name }}</td>
                  <td class="py-4 px-4">{{ formatSize(row.file_size) }}</td>
                  <td class="py-4 px-4">
                    <Badge :variant="row.backup_type === 1 ? 'secondary' : 'default'">
                      {{ row.backup_type === 1 ? '自动备份' : '手动备份' }}
                    </Badge>
                  </td>
                  <td class="py-4 px-4 text-muted-foreground">{{ row.gmt_create }}</td>
                  <td class="py-4 px-4">
                    <div class="flex justify-center gap-2">
                      <Button variant="outline" size="icon-sm" title="下载" @click="downloadBackup(row.id)">
                        <Download class="w-4 h-4" />
                      </Button>
                      <Button variant="outline" size="icon-sm" class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700" title="删除" @click="removeBackup(row.id)">
                        <Trash2 class="w-4 h-4" />
                      </Button>
                    </div>
                  </td>
                </tr>
                <tr v-if="!backups.length">
                  <td colspan="5" class="py-12 text-center text-muted-foreground">暂无备份记录</td>
                </tr>
              </tbody>
            </table>
            
            <div class="flex items-center justify-between p-4 border-t bg-white">
              <div class="text-sm text-muted-foreground min-w-[120px]">
                共 {{ page.total }} 条
              </div>
              <div class="flex-1 flex items-center justify-center gap-2">
                <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changePage(page.page_no - 1)" :disabled="page.page_no <= 1">
                  <ChevronLeft class="w-4 h-4" />
                </Button>
                <span class="text-sm text-muted-foreground whitespace-nowrap">第</span>
                <Input 
                  v-model="jumpPage" 
                  class="w-14 h-8 text-center px-1" 
                  @keyup.enter="handleJumpPage" 
                  @blur="handleJumpPage" 
                />
                <span class="text-sm text-muted-foreground whitespace-nowrap">页 / 共 {{ totalPages }} 页</span>
                <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changePage(page.page_no + 1)" :disabled="page.page_no >= totalPages">
                  <ChevronRight class="w-4 h-4" />
                </Button>
              </div>
              <div class="flex items-center space-x-2 min-w-[120px] justify-end">
                <span class="text-sm text-muted-foreground">显示条数</span>
                <Select v-model="page.page_size" @update:model-value="() => changePage(1)">
                  <SelectTrigger class="w-[100px] h-8">
                    <SelectValue placeholder="10条/页" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem :value="10">10条/页</SelectItem>
                    <SelectItem :value="20">20条/页</SelectItem>
                    <SelectItem :value="50">50条/页</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="space-y-6">
        <Card class="config-card">
          <CardHeader>
            <CardTitle class="serif-font text-lg">备份能力说明</CardTitle>
          </CardHeader>
          <CardContent>
            <div class="capability-list">
              <div class="capability-item">
                <span class="capability-dot success" />
                <div>
                  <strong>手动全量备份</strong>
                  <p>已接入后端，可立即生成备份记录。</p>
                </div>
              </div>
              <div class="capability-item">
                <span class="capability-dot success" />
                <div>
                  <strong>备份文件下载</strong>
                  <p>已接入后端，可下载已有备份文件。</p>
                </div>
              </div>
              <div class="capability-item">
                <span class="capability-dot warning" />
                <div>
                  <strong>自动备份策略</strong>
                  <p>当前后端没有策略保存接口，前端不提供假保存按钮。</p>
                </div>
              </div>
            </div>
          </CardContent>
        </Card>

        <Card class="status-card">
          <CardContent class="pt-6">
            <div class="status-item">
              <div class="label">数据库状态</div>
              <Badge variant="default">运行中</Badge>
            </div>
            <Separator class="my-4" />
            <div class="status-item">
              <div class="label">磁盘已用空间</div>
              <Progress :model-value="65" class="h-2" />
              <p class="tip mt-2">42.5 GB / 64 GB</p>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/store/theme'
import { Download, Trash2, Play, Loader2, ChevronLeft, ChevronRight } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import PageHeader from '@/components/PageHeader.vue'
import { adminContentApi, type BackupRecordInfo, type PageResult } from '@/api/content'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Input } from '@/components/ui/input'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Pagination, PaginationContent, PaginationItem } from '@/components/ui/pagination'
import { Progress } from '@/components/ui/progress'
import { Separator } from '@/components/ui/separator'

const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)

const loading = ref(false)
const backups = ref<BackupRecordInfo[]>([])
const page = ref<PageResult<BackupRecordInfo>>({ items: [], page_no: 1, page_size: 10, total: 0 })


const formatSize = (size = 0) => {
  if (size >= 1024 * 1024 * 1024) return `${(size / 1024 / 1024 / 1024).toFixed(2)} GB`
  if (size >= 1024 * 1024) return `${(size / 1024 / 1024).toFixed(2)} MB`
  if (size >= 1024) return `${(size / 1024).toFixed(2)} KB`
  return `${size} B`
}

const jumpPage = ref('1')
const totalPages = computed(() => Math.max(1, Math.ceil(page.value.total / page.value.page_size)))

const loadBackups = async (pageNo = page.value.page_no) => {
  loading.value = true
  try {
    const result = await adminContentApi.backups({ page_no: pageNo, page_size: page.value.page_size })
    page.value = result
    backups.value = result.items
    jumpPage.value = String(result.page_no)
  } finally {
    loading.value = false
  }
}

const changePage = (p: number) => {
  if (p < 1 || p > totalPages.value || p === page.value.page_no) return
  loadBackups(p)
}

const handleJumpPage = () => {
  const p = Number(jumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > totalPages.value) {
    jumpPage.value = String(page.value.page_no)
    return
  }
  changePage(p)
}

const createBackup = async () => {
  loading.value = true
  try {
    await adminContentApi.createBackup()
    toast.success('备份任务已完成')
    await loadBackups(1)
  } finally {
    loading.value = false
  }
}

const downloadBackup = (id: number) => {
  window.open(`/admin/backups/${id}/download`, '_blank')
}

const removeBackup = async (id: number) => {
  await confirm('确认删除这条备份记录吗？', '删除备份')
  await adminContentApi.deleteBackup(id)
  toast.success('已删除备份')
  await loadBackups()
}

onMounted(() => loadBackups())
</script>

<style scoped lang="scss">
.backup-container {
  color: #111827;

  .backup-card, .config-card {
    border: 1px solid #e7ebf0;
    border-radius: 10px;
    box-shadow: 0 10px 26px rgba(15, 23, 42, 0.03);
  }

  .tip {
    font-size: 12px;
    color: #94a3b8;
    margin: 0;
  }

  .status-item {
    .label {
      font-size: 13px;
      font-weight: 500;
      color: #475569;
      margin-bottom: 8px;
    }
  }

  .capability-list {
    display: grid;
    gap: 16px;
  }

  .capability-item {
    display: flex;
    gap: 12px;
    padding: 14px;
    border: 1px solid #edf0f4;
    border-radius: 9px;
    background: #fff;

    strong {
      color: #111827;
      font-size: 14px;
    }

    p {
      margin: 6px 0 0;
      color: #64748b;
      font-size: 12px;
      line-height: 1.6;
    }
  }

  .capability-dot {
    width: 10px;
    height: 10px;
    margin-top: 5px;
    border-radius: 50%;
    flex: 0 0 auto;

    &.success {
      background: #16a34a;
    }

    &.warning {
      background: #f59e0b;
    }
  }

  .table-footer {
    height: 62px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12px;
    padding: 0 24px;
    border-top: 1px solid #edf0f4;
    color: #4b5563;
    font-size: 14px;

    > span {
      margin-right: auto;
    }
  }
}
</style>
