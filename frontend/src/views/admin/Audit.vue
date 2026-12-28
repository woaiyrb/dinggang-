<template>
  <div class="audit-page">
    <page-header title="稿件审核" subtitle="管理和审核平台内投稿内容，支持多级审核与发布" />

    <div class="audit-layout">
      <section class="audit-main">
        <Tabs v-model="activeStatus" @update:model-value="changeStatus" class="ops-tabs">
            <TabsList class="tabs-list">
              <TabsTrigger
                v-for="tab in statusTabs"
                :key="tab.key"
                :value="tab.key"
              >
                {{ tab.label }}
                <span v-if="tab.key === activeStatus" class="ml-1">({{ page.total }})</span>
              </TabsTrigger>
            </TabsList>
          </Tabs>

        <div class="flex items-center justify-between mb-4 mt-6">
          <div class="flex flex-wrap items-center gap-2">
            <Select v-model="filters.team">
              <SelectTrigger class="w-[150px] h-[38px]">
                <SelectValue placeholder="全部分队" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem :value="ALL_FILTER_VALUE">全部分队</SelectItem>
                <SelectItem v-for="team in teams" :key="team.id" :value="String(team.id)">
                  {{ team.team_name }}
                </SelectItem>
              </SelectContent>
            </Select>
            <Select v-model="filters.category">
              <SelectTrigger class="w-[150px] h-[38px]">
                <SelectValue placeholder="稿件类型" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem :value="ALL_FILTER_VALUE">稿件类型</SelectItem>
                <SelectItem v-for="category in categories" :key="category.id" :value="String(category.id)">
                  {{ category.category_name }}
                </SelectItem>
              </SelectContent>
            </Select>
            <Select v-model="filters.status">
              <SelectTrigger class="w-[150px] h-[38px]">
                <SelectValue placeholder="审核状态" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem :value="ALL_FILTER_VALUE">审核状态</SelectItem>
                <SelectItem v-for="item in statusOptions" :key="item.value" :value="String(item.value)">
                  {{ item.label }}
                </SelectItem>
              </SelectContent>
            </Select>
            <input
              type="date"
              v-model="filters.dateRange"
              class="range-picker h-[38px] w-[200px] rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background file:border-0 file:bg-transparent file:text-foreground file:text-sm file:font-medium placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
            />
            <Button class="h-[38px] border border-[#85e5ad] bg-[#effff5] text-[#16b84f] hover:bg-[#daf9e6]" @click="loadArticles(1)">
              <RefreshCw class="w-4 h-4 mr-1" />刷新
            </Button>
          </div>
          <div v-if="userStore.isAdmin" class="flex items-center gap-2">
            <Button variant="outline" class="h-[38px]" @click="handleExport">
              <Download class="w-4 h-4 mr-1" />导出审核记录
            </Button>
            <Button variant="outline" class="h-[38px]" @click="handleArticleExport">
              <Download class="w-4 h-4 mr-1" />导出稿件
            </Button>
          </div>
        </div>

        <div class="bg-white border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-hidden mt-6">
          <div v-if="loading" class="flex items-center justify-center py-20 text-muted-foreground">
            <Loader2 class="w-6 h-6 animate-spin mr-2" />加载中...
          </div>
          <div v-else>
            <table class="w-full text-sm text-gray-700">
              <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
                <tr>
                  <th class="py-4 px-6 text-left w-[36%]">稿件信息</th>
                  <th class="py-4 px-4 w-[16%]">分队 / 作者</th>
                  <th class="py-4 px-4 w-[12%]">稿件类型</th>
                  <th class="py-4 px-4 w-[15%]">投稿时间</th>
                  <th class="py-4 px-4 w-[15%]">审核状态</th>
                  <th class="py-4 px-4 w-[6%]">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="item in auditList"
                  :key="item.id"
                  class="border-b hover:bg-[#f9fafb] transition-colors cursor-pointer text-center"
                  @click="selectArticle(item)"
                >
                  <td class="py-4 px-6 text-left">
                    <div class="manuscript-cell">
                      <img :src="item.cover" alt="" />
                      <div>
                        <strong>{{ item.title }}</strong>
                        <p>{{ item.summary }}</p>
                      </div>
                    </div>
                  </td>
                  <td class="py-4 px-4">
                    <div class="team-author">
                      <span>{{ item.team }}</span>
                      <small>{{ item.author }}</small>
                    </div>
                  </td>
                  <td class="py-4 px-4"><span class="type-chip" :class="item.typeTone">{{ item.type }}</span></td>
                  <td class="py-4 px-4">{{ item.time }}</td>
                  <td class="py-4 px-4"><span class="status-chip" :class="item.statusTone">{{ item.status }}</span></td>
                  <td class="py-4 px-4" @click.stop>
                    <div class="flex justify-center gap-2">
                      <Button variant="outline" size="icon-sm" title="审核" @click.stop="selectArticle(item)">
                        <Eye class="w-4 h-4" />
                      </Button>
                      <Button
                        v-if="userStore.isAdmin"
                        variant="outline"
                        size="icon-sm"
                        class="border-red-300 text-red-500 hover:bg-red-50 hover:text-red-700"
                        title="删除"
                        @click.stop="handleDeleteArticle(item)"
                      >
                        <Trash2 class="w-4 h-4" />
                      </Button>
                    </div>
                  </td>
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
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Download, RefreshCw, Eye, Loader2, ChevronLeft, ChevronRight, Trash2 } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import PageHeader from '@/components/PageHeader.vue'
import { adminFoundationApi, type TeamInfo } from '@/api/adminFoundation'
import { loadAllPages } from '@/utils/pagination'
import { useUserStore } from '@/store/user'
import { canTeamAudit } from '@/utils/roles'
import {
  adminContentApi,
  type ArticleInfo,
  type CategoryInfo,
  type PageResult
} from '@/api/content'
import { Button } from '@/components/ui/button'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Input } from '@/components/ui/input'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Pagination,
  PaginationContent,
  PaginationItem,
} from '@/components/ui/pagination'

type AuditItem = {
  id: number
  rawStatus: number
  title: string
  summary: string
  content: string
  team: string
  author: string
  type: string
  typeTone: string
  time: string
  status: string
  statusTone: string
  cover: string
}

const router = useRouter()
const activeStatus = ref('all')
const loading = ref(false)
const teams = ref<TeamInfo[]>([])
const categories = ref<CategoryInfo[]>([])
const page = ref<PageResult<ArticleInfo>>({ items: [], page_no: 1, page_size: 10, total: 0 })
const ALL_FILTER_VALUE = 'all'
const filters = ref({
  team: ALL_FILTER_VALUE,
  category: ALL_FILTER_VALUE,
  status: ALL_FILTER_VALUE,
  dateRange: ''
})

const userStore = useUserStore()
const isTeacherOnly = computed(() => userStore.isTeacher && !userStore.isAdmin)
  const isTeamAuditor = computed(() => canTeamAudit(userStore.roleCode))
  const currentUserTeamId = computed(() => userStore.identity?.team_id ?? null)
  const currentUserTeamName = computed(() => userStore.identity?.team_name?.trim() || '未绑定分队')

const statusTabs = computed(() => {
  const tabs = [
    { key: 'all', label: '全部稿件' },
    { key: 'pending', label: '待审核' },
    { key: 'approved', label: '审核通过' },
    { key: 'published', label: '已发布' },
    { key: 'returned', label: '已退回' },
    { key: 'rejected', label: '已驳回' }
  ]
  if (userStore.isAdmin) {
    tabs.push({ key: 'team-promoter', label: '分队宣传员' })
    tabs.push({ key: 'teacher', label: '驻县教师' })
    tabs.push({ key: 'center-promoter', label: '中心宣传员' })
    tabs.push({ key: 'news-leader', label: '新闻宣传负责人' })
    tabs.push({ key: 'center-leader', label: '中心负责人' })
  }
  return tabs
})

const getStatusText = (status?: number) => {
  if (status === undefined) return '未知';
  const map: Record<number, string> = {
    0: '草稿',
    1: '待分队初审(L1)',
    2: '待驻县教师审核(L2)',
    3: '待中心宣传员审核(L3)',
    4: '待新闻负责人审核(L4)',
    5: '待中心负责人终审(L5)',
    6: '审核通过',
    7: '已发布',
    8: '已退回',
    9: '已驳回'
  };
  return map[status] || '未知';
};

const statusOptions = [
  { value: 1, label: '待分队初审(L1)' },
  { value: 2, label: '待驻县教师审核(L2)' },
  { value: 3, label: '待中心宣传员审核(L3)' },
  { value: 4, label: '待新闻负责人审核(L4)' },
  { value: 5, label: '待中心负责人终审(L5)' },
  { value: 6, label: '审核通过' },
  { value: 7, label: '已发布' },
  { value: 8, label: '已退回' },
  { value: 9, label: '已驳回' },
  { value: 0, label: '草稿' }
]

const auditList = ref<AuditItem[]>([])



  const statusForTab = (key: string) => {
    if (key === 'team-promoter') return 1
    if (key === 'teacher') return 2
    if (key === 'center-promoter') return 3
    if (key === 'news-leader') return 4
    if (key === 'center-leader') return 5
    if (key === 'approved') return 6
    if (key === 'published') return 7
    if (key === 'returned') return 8
    if (key === 'rejected') return 9
    return undefined
  }

  const toneForStatus = (status = 0) => {
    if (status === 6) return 'cyan' // Approved
    if (status === 7) return 'green' // Published
    if (status === 8 || status === 9 || status === 0) return 'red' // Returned, Rejected, Draft
    if (status >= 1 && status <= 5) return 'purple'
    return 'orange'
  }

const toAuditItem = (item: ArticleInfo): AuditItem => ({
  id: item.id,
  rawStatus: Number(item.status || 0),
  title: item.title,
  summary: item.summary || '',
  content: item.content || '',
  team: item.team_name || '-',
  author: item.author_name || '-',
  type: item.category_name || (item.type === 2 ? '视频稿件' : '图文稿件'),
  typeTone: item.type === 2 ? 'blue' : 'green',
  time: item.gmt_create || item.submitted_time || '-',
  status: item.status_text || getStatusText(item.status) || '-',
  statusTone: toneForStatus(item.status),
  cover: item.cover_url || 'https://picsum.photos/seed/article-cover/160/120'
})

const selectArticle = (item: AuditItem) => {
  router.push({ name: 'AdminAuditDetail', params: { id: item.id } })
}

const jumpPage = ref('1')

const totalPages = computed(() => Math.max(1, Math.ceil(page.value.total / page.value.page_size)))

  const loadArticles = async (pageNo = 1) => {
    loading.value = true
    try {
      const tabStatus = statusForTab(activeStatus.value)
      const status = filters.value.status === ALL_FILTER_VALUE ? tabStatus : filters.value.status
      const teamId = filters.value.team === ALL_FILTER_VALUE ? undefined : filters.value.team
      const params = {
        page_no: pageNo,
      page_size: page.value.page_size,
      status,
      team_id: teamId,
      category_id: filters.value.category === ALL_FILTER_VALUE ? undefined : filters.value.category
    }
      const result =
        activeStatus.value === 'all' || activeStatus.value === 'returned' || activeStatus.value === 'published' || activeStatus.value === 'rejected' || activeStatus.value === 'approved'
          ? await adminContentApi.articles(params)
          : await adminContentApi.auditTodos(params)
    page.value = result
    auditList.value = result.items.map(toAuditItem)
    jumpPage.value = String(result.page_no)
  } finally {
    loading.value = false
  }
}

const changePage = (p: number) => {
  if (p < 1 || p > totalPages.value || p === page.value.page_no) return
  loadArticles(p)
}

const handleJumpPage = () => {
  const p = Number(jumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > totalPages.value) {
    jumpPage.value = String(page.value.page_no)
    return
  }
  changePage(p)
}

const changeStatus = async (key: string | number) => {
  activeStatus.value = String(key)
  filters.value.status = ALL_FILTER_VALUE
  await loadArticles(1)
}

const handleExport = async () => {
  try {
    const response = await adminContentApi.exportAuditRecords()
    const blob = response.data
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `audit-records-${new Date().toISOString().slice(0, 10)}.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    toast.success('审核记录已导出')
  } catch {
    toast.error('导出失败，请稍后重试')
  }
}

const handleDeleteArticle = async (item: AuditItem) => {
  try {
    await confirm(`确认删除稿件《${item.title}》吗？删除后不可恢复。`, '删除稿件', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await adminContentApi.deleteArticle(item.id)
    toast.success('稿件已删除')
    await loadArticles(page.value.page_no)
  } catch (err) {
    if (err !== 'cancel') {
      console.error('删除稿件失败:', err)
      toast.error(err instanceof Error ? err.message : '删除失败，请稍后重试')
    }
  }
}

const handleArticleExport = async () => {
  try {
    const response = await adminContentApi.exportArticles()
    const blob = response.data
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `articles-${new Date().toISOString().slice(0, 10)}.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    toast.success('稿件数据已导出')
  } catch {
    toast.error('导出失败，请稍后重试')
  }
}

onMounted(async () => {
  teams.value = await loadAllPages(pageNo => adminFoundationApi.getTeams({ page_no: pageNo, page_size: 100 }))
  const categoryList = await adminContentApi.categories()
  categories.value = categoryList
  await loadArticles(1)
})
</script>

<style scoped lang="scss">
.audit-page {
  color: #111827;

  :deep(.page-header) {
    margin-bottom: 24px;
  }

  :deep(.page-header .title) {
    font-family: var(--font-sans);
    font-size: 23px;
    font-weight: 800;
    letter-spacing: 0;
  }

  :deep(.page-header .subtitle) {
    margin-top: 8px;
    color: #4b5563;
    font-size: 14px;
  }
}

.audit-layout {
  display: block;
}

.audit-main {
  width: 100%;
}

.teacher-team-filter {
  display: inline-flex;
  align-items: center;
  min-width: 180px;
  height: 38px;
  padding: 0 14px;
  border: 1px solid #bbf7d0;
  border-radius: 8px;
  background: #f0fdf4;
  color: #15803d;
  font-size: 14px;
  font-weight: 600;
}

.tabs-list {
    margin-bottom: 24px;
    background: #f3f4f6;
    padding: 4px;
    border-radius: 8px;
    display: inline-flex;

    :deep([data-state="active"]) {
      color: #18c752;
      font-weight: 700;
    }

    :deep([data-state="inactive"]) {
      color: #6b7280;
      font-weight: 600;
    }
  }

.table-card {
  background: #fff;
  border: 1px solid #e7ebf0;
  border-radius: 10px;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.03);
  margin-top: 24px;
  overflow: hidden;
}

.audit-table {
  width: 100%;
  border-collapse: collapse;
  color: #374151;
  font-size: 14px;

  thead {
    background: #fbfcfd;
  }

  th,
  td {
    height: 100px;
    border-bottom: 1px solid #edf0f4;
    text-align: center;
    vertical-align: middle;
    font-weight: 400;
  }

  th {
    height: 52px;
    color: #1f2937;
    font-weight: 700;
    font-size: 14px;
    text-align: center;
  }

  th:first-child,
  td:first-child {
    padding-left: 24px;
    text-align: left;
  }

  th:nth-child(1) { width: 36%; }
  th:nth-child(2) { width: 16%; }
  th:nth-child(3) { width: 12%; }
  th:nth-child(4) { width: 15%; }
  th:nth-child(5) { width: 15%; }
  th:nth-child(6) { width: 6%; }

  tbody tr {
    cursor: pointer;
    transition: background-color 0.2s ease;

    &:hover {
      background: #f9fafb;
    }
  }
}

.manuscript-cell {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 16px;
  text-align: left;

  img {
    width: 70px;
    height: 70px;
    border-radius: 6px;
    object-fit: cover;
  }

  strong {
    display: block;
    color: #111827;
    font-size: 15px;
    font-weight: 600;
  }

  p {
    max-width: 240px;
    margin: 12px 0 0;
    overflow: hidden;
    color: #6b7280;
    font-size: 13px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.team-author {
  display: grid;
  gap: 8px;

  span {
    color: #374151;
    font-weight: 500;
  }

  small {
    color: #6b7280;
    font-size: 13px;
  }
}

.type-chip,
.status-chip {
  display: inline-flex;
  align-items: center;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.type-chip.green,
.status-chip.green {
  background: #daf9e6;
  color: #16a34a;
}

.type-chip.blue {
  background: #e4f2ff;
  color: #1687e8;
}

.type-chip.yellow {
  background: #fff3dc;
  color: #f08a00;
}

.type-chip.red,
.status-chip.red {
  background: #ffe5e8;
  color: #f0444f;
}

.status-chip.orange {
  background: #fff1d9;
  color: #f09600;
}

.status-chip.purple {
  background: #f1eaff;
  color: #7c50e8;
}

.row-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.table-footer {
  height: 66px;
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 0 24px;
  border-top: 1px solid #edf0f4;
  color: #4b5563;
  font-size: 14px;

  > span {
    margin-right: auto;
  }
}
</style>
