<template>
  <div class="space-y-6">
    <PageHeader
      title="平台公告管理"
      subtitle="发布公告、开启活动征稿，在收件箱统一查看学生稿件。"
    />

    <div class="flex flex-wrap items-center justify-between gap-3">
      <div class="flex flex-wrap items-center gap-2">
        <div class="relative w-[320px]">
          <Search class="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            v-model="search"
            class="h-[38px] pl-9"
            placeholder="搜索公告标题或内容"
            @keyup.enter="handleSearch"
          />
        </div>
        <Button variant="outline" class="h-[38px]" @click="handleSearch">搜索</Button>
      </div>
      <div class="flex gap-2">
        <Button variant="outline" class="h-[38px]" @click="openInbox()"><Inbox class="mr-2 h-4 w-4" />收件箱</Button>
        <Button class="h-[38px]" @click="openEditor()"><Plus class="mr-1 h-4 w-4" />发布公告</Button>
      </div>
    </div>

    <div class="overflow-hidden rounded-[10px] border bg-white shadow-[0_10px_26px_rgba(15,23,42,0.03)]">
      <div v-if="loading" class="flex items-center justify-center py-20 text-muted-foreground">
        <Loader2 class="mr-2 h-6 w-6 animate-spin" />加载中...
      </div>

      <template v-else>
        <div class="overflow-x-auto">
        <table class="w-full min-w-[1000px] text-sm text-gray-700">
          <thead class="border-b bg-[#fbfcfd] text-center font-bold text-gray-900">
            <tr>
              <th class="w-[25%] px-6 py-4 text-left">公告信息</th>
              <th class="w-[35%] px-6 py-4 text-left">内容预览</th>
              <th class="w-[12%] px-4 py-4 text-center">阅读情况</th>
              <th class="w-[10%] px-4 py-4 text-center">状态</th>
              <th class="w-[13%] px-4 py-4 text-center">操作</th>
            </tr>
          </thead>
          <tbody>
            <template v-for="row in announcements" :key="row.id">
              <tr class="border-b text-center transition-colors hover:bg-[#f9fafb]">
                <td class="px-6 py-4 text-left">
                  <div class="flex items-center gap-4">
                    <div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-[10px] bg-[#e8f8ef] text-[#2ecc71]">
                      <Bell class="h-5 w-5" />
                    </div>
                    <div class="min-w-0">
                      <div class="truncate text-[15px] font-semibold text-[#1e293b]">{{ row.title }}</div>
                      <div class="mt-1 text-xs text-[#94a3b8]">
                        {{ row.publisher_name || '平台管理员' }} · {{ formatTime(row.publish_time || row.gmt_create) }}
                      </div>
                    </div>
                  </div>
                </td>
                <td class="px-6 py-4 text-left">
                  <span class="line-clamp-2 text-[13px] text-[#64748b]">{{ stripHtml(row.content) }}</span>
                </td>
                <td class="px-4 py-4">
                  <button class="read-stats" type="button" @click="openReadStats(row)">
                    <span class="read-done">已读 {{ row.read_count ?? 0 }}</span>
                    <span class="read-pending">未读 {{ row.unread_count ?? 0 }}</span>
                  </button>
                </td>
                <td class="px-4 py-4">
                  <span
                    class="inline-flex h-[26px] items-center rounded-full px-[10px] text-xs font-bold"
                    :class="row.status === 1 ? 'bg-[#daf9e6] text-[#16a34a]' : 'bg-[#fff1d9] text-[#f09600]'"
                  >
                    {{ row.status === 1 ? '已发布' : '已下线' }}
                  </span>
                  <p v-if="row.submission_enabled" class="mt-2 whitespace-nowrap text-xs text-emerald-600">{{ row.status === 1 ? '正在收稿' : '收稿已暂停' }}</p>
                </td>
                <td class="px-4 py-4">
                  <div class="flex justify-center gap-2">
                    <Button variant="outline" size="sm" @click="openInbox(row)"><Inbox class="mr-1 h-4 w-4" />收件箱</Button>
                    <Button variant="outline" size="icon-sm" title="编辑" @click="openEditor(row)">
                      <Pencil class="h-4 w-4" />
                    </Button>
                    <Button
                      variant="outline"
                      size="icon-sm"
                      title="提醒未读人员"
                      :disabled="(row.unread_count ?? 0) <= 0"
                      @click="remindUnread(row)"
                    >
                      <BellRing class="h-4 w-4" />
                    </Button>
                    <Button
                      variant="outline"
                      size="icon-sm"
                      class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700"
                      title="删除"
                      @click="deleteAnnouncement(row)"
                    >
                      <Trash2 class="h-4 w-4" />
                    </Button>
                  </div>
                </td>
              </tr>
            </template>
            <tr v-if="!announcements.length">
              <td colspan="5" class="py-12 text-center text-muted-foreground">暂无数据</td>
            </tr>
          </tbody>
        </table>
        </div>

        <div class="flex items-center justify-between border-t bg-white p-4">
          <div class="min-w-[120px] text-sm text-muted-foreground">共 {{ total }} 条</div>
          <div class="flex flex-1 items-center justify-center gap-2">
            <Button variant="outline" size="icon-sm" class="h-8 w-8" :disabled="pageNo <= 1" @click="changePage(pageNo - 1)">
              <ChevronLeft class="h-4 w-4" />
            </Button>
            <span class="whitespace-nowrap text-sm text-muted-foreground">第</span>
            <Input
              v-model="jumpPage"
              class="h-8 w-14 px-1 text-center"
              @keyup.enter="handleJumpPage"
              @blur="handleJumpPage"
            />
            <span class="whitespace-nowrap text-sm text-muted-foreground">页 / 共 {{ totalPages }} 页</span>
            <Button variant="outline" size="icon-sm" class="h-8 w-8" :disabled="pageNo >= totalPages" @click="changePage(pageNo + 1)">
              <ChevronRight class="h-4 w-4" />
            </Button>
          </div>
          <div class="flex min-w-[140px] items-center justify-end gap-2">
            <span class="text-sm text-muted-foreground">每页</span>
            <Select :model-value="String(pageSize)" @update:model-value="onPageSizeChange">
              <SelectTrigger class="h-8 w-[100px]">
                <SelectValue placeholder="10 条/页" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="10">10 条/页</SelectItem>
                <SelectItem value="20">20 条/页</SelectItem>
                <SelectItem value="50">50 条/页</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </div>
      </template>
    </div>

    <Dialog v-model:open="editorVisible">
      <DialogScrollContent class="max-h-[90vh] max-w-[960px] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{{ editingId ? '编辑公告' : '发布公告' }}</DialogTitle>
        </DialogHeader>
        <div class="bg-[#f8f9fb] px-6 py-4">
          <div class="mx-auto grid max-w-[920px] gap-6 rounded-[10px] border bg-white p-6 shadow-sm">
            <div class="grid gap-2">
              <Label for="announcement-title">公告标题 <span class="text-red-500">*</span></Label>
              <Input id="announcement-title" v-model="form.title" maxlength="80" placeholder="请输入公告标题" />
              <span class="text-right text-xs text-muted-foreground">{{ form.title.length }}/80</span>
            </div>
            <div class="grid gap-2">
              <Label for="announcement-content">公告内容 <span class="text-red-500">*</span></Label>
              <textarea
                id="announcement-content"
                v-model="form.content"
                placeholder="请输入公告内容"
                class="flex min-h-[280px] w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
              />
              <span class="text-right text-xs text-muted-foreground">{{ form.content.length }} 字</span>
            </div>
            <div class="space-y-4 rounded-lg border bg-slate-50 p-4">
              <div class="flex items-center justify-between gap-4">
                <div>
                  <Label for="announcement-submission-enabled">开启活动收稿</Label>
                  <p class="mt-1 text-xs leading-6 text-muted-foreground">开启后，学生可在网页和小程序公告中直接投稿。关闭后保留已收到的稿件。</p>
                </div>
                <Switch id="announcement-submission-enabled" v-model="form.submission_enabled" />
              </div>
              <div v-if="form.submission_enabled" class="grid gap-2">
                <Label for="announcement-submission-requirements">投稿要求 / 格式说明</Label>
                <textarea id="announcement-submission-requirements" v-model="form.submission_requirements" maxlength="2000" rows="3" class="rounded-md border bg-white px-3 py-2 text-sm" placeholder="例如：讲述一个真实的支教故事，正文分段填写。学生投稿时可查看这些要求。" />
                <span class="text-right text-xs text-muted-foreground">{{ form.submission_requirements.length }}/2000</span>
                <p class="text-xs leading-6 text-muted-foreground">统一稿件格式：标题居中，自动附上分队、学生姓名和提交时间；正文统一字号、行距和段落缩进。</p>
              </div>
            </div>
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="editorVisible = false">取消</Button>
          <Button :disabled="saving" @click="saveAnnouncement">
            <Loader2 v-if="saving" class="mr-1 h-4 w-4 animate-spin" />
            保存
          </Button>
        </DialogFooter>
      </DialogScrollContent>
    </Dialog>
    <AnnouncementInboxDialog v-model:open="inboxVisible" :announcement="inboxAnnouncement" />

    <Dialog v-model:open="readStatsVisible">
      <DialogContent class="max-w-[760px]">
        <DialogHeader>
          <DialogTitle>公告阅读详情</DialogTitle>
        </DialogHeader>
        <div class="read-detail-head">
          <strong>{{ currentReadAnnouncement?.title || '-' }}</strong>
          <span>按分队统计已读、未读情况</span>
        </div>
        <div v-if="readStatsLoading" class="flex items-center justify-center py-12 text-muted-foreground">
          <Loader2 class="mr-2 h-5 w-5 animate-spin" />加载中...
        </div>
        <table v-else class="read-detail-table">
          <thead>
            <tr>
              <th>分队</th>
              <th>实习区域</th>
              <th>通知人数</th>
              <th>已读</th>
              <th>未读</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in readStats" :key="item.team_id ?? item.team_name ?? 'none'">
              <td>{{ item.team_name || '未绑定分队' }}</td>
              <td>{{ item.region || '-' }}</td>
              <td>{{ item.total_count || 0 }}</td>
              <td class="read-ok">{{ item.read_count || 0 }}</td>
              <td class="read-warn">{{ item.unread_count || 0 }}</td>
            </tr>
            <tr v-if="!readStats.length">
              <td colspan="5" class="empty-cell">暂无阅读记录</td>
            </tr>
          </tbody>
        </table>
      </DialogContent>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Bell, BellRing, ChevronLeft, ChevronRight, Inbox, Loader2, Pencil, Plus, Search, Trash2 } from 'lucide-vue-next'
import PageHeader from '@/components/PageHeader.vue'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogScrollContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Switch } from '@/components/ui/switch'
import AnnouncementInboxDialog from '@/components/announcements/AnnouncementInboxDialog.vue'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { confirm } from '@/lib/confirm'
import { toast } from '@/lib/toast'
import { adminContentApi, type PlatformAnnouncementInfo, type PlatformAnnouncementReadStatInfo } from '@/api/content'

const search = ref('')
const loading = ref(false)
const saving = ref(false)
const announcements = ref<PlatformAnnouncementInfo[]>([])
const readStats = ref<PlatformAnnouncementReadStatInfo[]>([])
const editorVisible = ref(false)
const readStatsVisible = ref(false)
const readStatsLoading = ref(false)
const editingId = ref<number | null>(null)
const currentReadAnnouncement = ref<PlatformAnnouncementInfo | null>(null)
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)
const jumpPage = ref('1')
const inboxVisible = ref(false)
const inboxAnnouncement = ref<PlatformAnnouncementInfo | null>(null)
const openInbox = (announcement?: PlatformAnnouncementInfo) => {
  inboxAnnouncement.value = announcement || null
  inboxVisible.value = true
}

const form = ref({
  title: '',
  content: '',
  submission_enabled: false,
  submission_requirements: '',
  status: 1,
  sort_no: 0,
})

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))

const stripHtml = (html?: string) => {
  if (!html) return ''
  return html.replace(/<[^>]*>?/gm, '').replace(/&nbsp;/g, ' ')
}

const formatTime = (value?: string) => {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}

const loadAnnouncements = async () => {
  loading.value = true
  try {
    const result = await adminContentApi.platformAnnouncements({
      page_no: pageNo.value,
      page_size: pageSize.value,
      keyword: search.value.trim() || undefined,
    })
    const safeTotalPages = Math.max(1, Math.ceil(result.total / result.page_size))
    if (result.total > 0 && result.items.length === 0 && result.page_no > safeTotalPages) {
      pageNo.value = safeTotalPages
      return
    }
    announcements.value = result.items
    total.value = result.total
    pageNo.value = result.page_no
    pageSize.value = result.page_size
    jumpPage.value = String(result.page_no)
  } finally {
    loading.value = false
  }
}

const handleSearch = async () => {
  pageNo.value = 1
  jumpPage.value = '1'
  await loadAnnouncements()
}

const changePage = async (page: number) => {
  if (page < 1 || page > totalPages.value || page === pageNo.value) return
  pageNo.value = page
  jumpPage.value = String(page)
  await loadAnnouncements()
}

const handleJumpPage = async () => {
  const page = Number(jumpPage.value)
  if (!Number.isInteger(page) || page < 1 || page > totalPages.value) {
    jumpPage.value = String(pageNo.value)
    return
  }
  await changePage(page)
}

const onPageSizeChange = async (val: unknown) => {
  if (!val) return
  pageSize.value = Number(val)
  pageNo.value = 1
  jumpPage.value = '1'
  await loadAnnouncements()
}

const openEditor = (item?: PlatformAnnouncementInfo) => {
  editingId.value = item?.id || null
  form.value = {
    title: item?.title || '',
    content: item?.content || '',
    submission_enabled: Boolean(item?.submission_enabled),
    submission_requirements: item?.submission_requirements || '',
    status: item?.status ?? 1,
    sort_no: item?.sort_no ?? 0,
  }
  editorVisible.value = true
}

const saveAnnouncement = async () => {
  if (saving.value) return
  const payload = {
    title: form.value.title.trim(),
    content: form.value.content.trim(),
    status: form.value.status,
    sort_no: form.value.sort_no,
    submission_enabled: form.value.submission_enabled,
    submission_requirements: form.value.submission_requirements.trim(),
  }
  if (!payload.title || !payload.content) {
    toast.warning('请填写公告标题和内容')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await adminContentApi.updatePlatformAnnouncement(editingId.value, payload)
    } else {
      await adminContentApi.createPlatformAnnouncement(payload)
    }
    editorVisible.value = false
    toast.success('公告已保存')
    await loadAnnouncements()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '公告保存失败，请重试')
  } finally {
    saving.value = false
  }
}

const openReadStats = async (item: PlatformAnnouncementInfo) => {
  currentReadAnnouncement.value = item
  readStatsVisible.value = true
  readStatsLoading.value = true
  try {
    readStats.value = await adminContentApi.platformAnnouncementReadStats(item.id)
  } finally {
    readStatsLoading.value = false
  }
}

const remindUnread = async (item: PlatformAnnouncementInfo) => {
  const count = await adminContentApi.remindUnreadPlatformAnnouncement(item.id)
  toast.success(count > 0 ? `已提醒 ${count} 名未读人员` : '暂无需要提醒的未读人员')
  await loadAnnouncements()
}

const deleteAnnouncement = async (item: PlatformAnnouncementInfo) => {
  try {
    await confirm(`确定删除公告“${item.title}”吗？`, '删除公告', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await adminContentApi.deletePlatformAnnouncement(item.id)
    toast.success('公告已删除')
    if (announcements.value.length === 1 && pageNo.value > 1) pageNo.value -= 1
    await loadAnnouncements()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '公告删除失败')
  }
}

onMounted(() => {
  void loadAnnouncements()
})
</script>

<style scoped lang="scss">
.read-stats {
  display: inline-grid;
  gap: 4px;
  border: 0;
  background: transparent;
  text-align: left;
  cursor: pointer;

  span {
    display: inline-flex;
    align-items: center;
    height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    white-space: nowrap;
  }

  .read-done {
    background: #daf9e6;
    color: #16a34a;
  }

  .read-pending {
    background: #fff1d9;
    color: #f09600;
  }
}

.read-detail-head {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px 0 16px;
  border-bottom: 1px solid #eef2f7;

  strong {
    color: #111827;
    font-size: 16px;
  }

  span {
    color: #64748b;
    font-size: 13px;
  }
}

.read-detail-table {
  width: 100%;
  margin-top: 16px;
  border-collapse: collapse;
  color: #374151;
  font-size: 14px;

  th,
  td {
    padding: 12px;
    border-bottom: 1px solid #eef2f7;
    text-align: left;
  }

  th {
    background: #f8fafc;
    color: #111827;
    font-weight: 800;
  }

  .read-ok {
    color: #16a34a;
    font-weight: 800;
  }

  .read-warn {
    color: #f09600;
    font-weight: 800;
  }

  .empty-cell {
    padding: 28px;
    color: #94a3b8;
    text-align: center;
  }
}
</style>
