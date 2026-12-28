<template>
  <Dialog :open="open" @update:open="emit('update:open', $event)">
    <DialogScrollContent class="w-[calc(100%_-_2rem)] max-w-[1100px] gap-0 rounded-xl p-0">
      <DialogHeader class="border-b px-6 py-5 pr-10">
        <DialogTitle>收件箱</DialogTitle>
        <DialogDescription>{{ announcement ? `活动：${announcement.title}` : '查看各征稿活动收到的学生稿件' }}</DialogDescription>
      </DialogHeader>

      <div v-if="activeId !== null" class="max-h-[72vh] overflow-auto p-6">
        <div class="mb-5 flex flex-wrap items-center justify-between gap-3">
          <Button variant="outline" size="sm" @click="backToInbox"><ArrowLeft class="mr-2 h-4 w-4" />返回收件箱</Button>
          <span v-if="detail" class="text-sm text-muted-foreground">收稿编号 #{{ detail.id }}</span>
        </div>
        <div v-if="detailLoading" class="inbox-state" role="status"><Loader2 class="h-6 w-6 animate-spin" />正在加载稿件...</div>
        <div v-else-if="detailError" class="inbox-state" role="alert">
          <p>{{ detailError }}</p><Button variant="outline" @click="openSubmission(activeId)">重试</Button>
        </div>
        <template v-else-if="detail">
          <div v-if="readError" class="mb-4 flex flex-wrap items-center gap-3 text-sm text-amber-700" role="alert">
            <span>稿件已打开，但已读状态同步失败。</span>
            <Button variant="outline" size="sm" :disabled="marking" @click="markCurrentRead">重试标记已读</Button>
          </div>
          <AnnouncementManuscript :submission="detail" />
        </template>
      </div>

      <div v-else class="space-y-4 px-6 py-5">
        <form class="flex flex-wrap items-center gap-3" @submit.prevent="searchInbox">
          <label class="min-w-[180px] flex-1">
            <span class="sr-only">搜索活动、标题、学生或分队</span>
            <Input v-model="keyword" placeholder="搜索活动、标题、学生或分队" maxlength="120" />
          </label>
          <label>
            <span class="sr-only">稿件阅读状态</span>
            <select v-model="readFilter" class="h-9 rounded-md border bg-white px-3 text-sm" @change="searchInbox">
              <option value="all">全部稿件</option><option value="unread">未读稿件</option><option value="read">已读稿件</option>
            </select>
          </label>
          <Button type="submit" variant="outline"><Search class="mr-2 h-4 w-4" />搜索</Button>
          <Button type="button" variant="ghost" :disabled="loading" @click="loadInbox"><RefreshCw class="mr-2 h-4 w-4" />刷新</Button>
        </form>
        <p class="text-xs leading-6 text-muted-foreground">分队和学生姓名在投稿时自动记录。所有稿件统一显示标题、署名、提交时间和正文。</p>

        <div v-if="loading" class="inbox-state" role="status"><Loader2 class="h-6 w-6 animate-spin" />正在加载收件箱...</div>
        <div v-else-if="listError" class="inbox-state" role="alert"><p>{{ listError }}</p><Button variant="outline" @click="loadInbox">重新加载</Button></div>
        <div v-else class="max-h-[48vh] overflow-auto rounded-lg border" tabindex="0" role="region" aria-label="收件箱稿件列表">
          <table class="inbox-table">
            <thead><tr><th>状态</th><th>稿件 / 活动</th><th>分队</th><th>学生姓名</th><th>提交时间</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="item in items" :key="item.id">
                <td><span class="rounded-full px-2 py-1 text-xs" :class="item.is_read ? 'bg-slate-100 text-slate-500' : 'bg-emerald-50 text-emerald-700'">{{ item.is_read ? '已读' : '未读' }}</span></td>
                <td class="max-w-[300px]">
                  <button type="button" class="inbox-title" @click="openSubmission(item.id)">{{ item.title }}</button>
                  <p class="mt-1 truncate text-xs text-muted-foreground" :title="item.announcement_title">{{ item.announcement_title }}</p>
                </td>
                <td>{{ item.team_name }}</td><td>{{ item.student_name }}</td><td>{{ formatTime(item.submitted_time) }}</td>
                <td><Button variant="ghost" size="sm" :aria-label="`查看稿件：${item.title}`" @click="openSubmission(item.id)">查看稿件</Button></td>
              </tr>
              <tr v-if="!items.length"><td colspan="6" class="py-16 text-center text-muted-foreground">{{ keyword.trim() || readFilter !== 'all' ? '没有符合条件的稿件' : '暂未收到稿件，学生提交后会显示在这里' }}</td></tr>
            </tbody>
          </table>
        </div>
        <div class="flex flex-wrap items-center justify-between gap-3 text-sm text-muted-foreground">
          <span>共 {{ total }} 篇稿件</span>
          <div class="flex items-center gap-3">
            <Button variant="outline" size="sm" :disabled="loading || pageNo <= 1" @click="changePage(pageNo - 1)">上一页</Button>
            <span>{{ pageNo }} / {{ totalPages }}</span>
            <Button variant="outline" size="sm" :disabled="loading || pageNo >= totalPages" @click="changePage(pageNo + 1)">下一页</Button>
          </div>
        </div>
      </div>
    </DialogScrollContent>
  </Dialog>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { ArrowLeft, Loader2, RefreshCw, Search } from 'lucide-vue-next'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Dialog, DialogDescription, DialogHeader, DialogScrollContent, DialogTitle } from '@/components/ui/dialog'
import { announcementSubmissionApi, type AnnouncementSubmissionInfo } from '@/api/announcementSubmissions'
import type { PlatformAnnouncementInfo } from '@/api/content'
import AnnouncementManuscript from './AnnouncementManuscript.vue'

const props = defineProps<{ open: boolean; announcement: PlatformAnnouncementInfo | null }>()
const emit = defineEmits<{ 'update:open': [value: boolean] }>()
const items = ref<AnnouncementSubmissionInfo[]>([])
const keyword = ref('')
const readFilter = ref('all')
const pageNo = ref(1)
const total = ref(0)
const pageSize = 20
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))
const loading = ref(false)
const listError = ref('')
const activeId = ref<number | null>(null)
const detail = ref<AnnouncementSubmissionInfo | null>(null)
const detailLoading = ref(false)
const detailError = ref('')
const readError = ref(false)
const marking = ref(false)
let listVersion = 0
let detailVersion = 0
let inboxVersion = 0
const formatTime = (value: string) => value?.replace('T', ' ').slice(0, 16) || '-'

async function loadInbox() {
  const version = ++listVersion
  loading.value = true
  listError.value = ''
  try {
    const result = await announcementSubmissionApi.adminList({
      announcement_id: props.announcement?.id,
      keyword: keyword.value.trim() || undefined,
      is_read: readFilter.value === 'all' ? undefined : readFilter.value === 'read',
      page_no: pageNo.value, page_size: pageSize,
    })
    if (version !== listVersion || !props.open) return
    total.value = result.total
    if (pageNo.value > totalPages.value) { pageNo.value = totalPages.value; await loadInbox(); return }
    items.value = result.items
  } catch (error) {
    if (version !== listVersion || !props.open) return
    items.value = []
    total.value = 0
    listError.value = error instanceof Error ? error.message : '收件箱加载失败，请重试'
  } finally {
    if (version === listVersion) loading.value = false
  }
}

function searchInbox() { pageNo.value = 1; void loadInbox() }
function changePage(page: number) { pageNo.value = page; void loadInbox() }

async function markCurrentRead() {
  const current = detail.value
  const version = detailVersion
  const currentInboxVersion = inboxVersion
  if (!current || current.is_read || marking.value) return
  marking.value = true
  readError.value = false
  try {
    await announcementSubmissionApi.markRead(current.id)
    if (currentInboxVersion !== inboxVersion || !props.open) return
    current.is_read = true
    const row = items.value.find(item => item.id === current.id)
    if (row) row.is_read = true
    if (activeId.value === null) void loadInbox()
  } catch {
    if (version === detailVersion && props.open) readError.value = true
  } finally {
    if (version === detailVersion) marking.value = false
  }
}

async function openSubmission(id: number) {
  const version = ++detailVersion
  activeId.value = id
  detail.value = null
  detailLoading.value = true
  detailError.value = ''
  readError.value = false
  marking.value = false
  try {
    const result = await announcementSubmissionApi.adminGet(id)
    if (version !== detailVersion || !props.open) return
    if (!result) throw new Error('稿件不存在或无法查看')
    detail.value = result
    void markCurrentRead()
  } catch (error) {
    if (version === detailVersion && props.open) detailError.value = error instanceof Error ? error.message : '稿件加载失败'
  } finally {
    if (version === detailVersion) detailLoading.value = false
  }
}

function backToInbox() { detailVersion++; activeId.value = null; detail.value = null; void loadInbox() }
watch(() => [props.open, props.announcement?.id] as const, () => {
  listVersion++; detailVersion++; inboxVersion++
  activeId.value = null
  detail.value = null
  if (props.open) {
    keyword.value = ''; readFilter.value = 'all'; pageNo.value = 1
    void loadInbox()
  }
}, { immediate: true })
onBeforeUnmount(() => { listVersion++; detailVersion++; inboxVersion++ })
</script>

<style scoped>
.inbox-state { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 16px; min-height: 240px; color: #64748b; }
.inbox-table { width: 100%; min-width: 780px; border-collapse: collapse; font-size: 13px; }
.inbox-table th, .inbox-table td { padding: 14px 16px; text-align: left; border-bottom: 1px solid #edf0f4; }
.inbox-table th { position: sticky; top: 0; background: #f8fafc; color: #475569; z-index: 1; white-space: nowrap; }
.inbox-table tbody tr:hover { background: #fafcfb; }
.inbox-title { text-align: left; font-weight: 600; color: #1e293b; overflow-wrap: anywhere; }
.inbox-title:hover { color: var(--primary-color); text-decoration: underline; }
.inbox-title:focus-visible { outline: 2px solid var(--primary-color); outline-offset: 4px; }
</style>
