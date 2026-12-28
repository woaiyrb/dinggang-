<template>
  <div class="practice-materials space-y-5">
    <PageHeader title="实习素材收件箱" subtitle="接收学生与教师的微言实习、光影实习素材，采编决定按分队归档。" />
    <div v-if="!canManage" class="material-note" role="alert">仅管理员可以查看素材收件箱。</div>
    <template v-else>
      <form class="material-panel" @submit.prevent="searchInbox">
        <fieldset :disabled="deciding" class="material-filters !mb-0">
          <legend class="sr-only">筛选实习素材</legend>
          <label class="material-field">素材类型<select v-model="kindFilter" @change="searchInbox"><option value="all">全部类型</option><option value="MICRO">微言实习</option><option value="LIGHT">光影实习</option></select></label>
          <label class="material-field">所属分队<select v-model="teamFilter" :disabled="teamsLoading" @change="searchInbox"><option value="all">全部分队</option><option v-for="team in teams" :key="team.id" :value="String(team.id)">{{ team.team_name }}</option></select></label>
          <label class="material-field material-search">搜索素材<input v-model="keyword" type="search" maxlength="100" placeholder="搜索标题、正文、投稿人或事件" /></label>
          <Button type="submit" variant="outline"><Search class="mr-2 h-4 w-4" />搜索</Button><Button type="button" variant="ghost" @click="resetFilters">重置</Button><Button type="button" variant="outline" :disabled="loading" @click="loadInbox"><RefreshCw class="mr-2 h-4 w-4" />刷新</Button>
        </fieldset>
        <div v-if="teamsError" class="material-error mt-4" role="alert"><span>{{ teamsError }}</span><Button type="button" variant="outline" size="sm" :disabled="teamsLoading" @click="loadTeams">重试分队选项</Button></div>
      </form>

      <div class="archive-folders" aria-label="素材收件箱与归档文件夹">
        <button v-for="folder in folders" :key="folder.status" type="button" class="archive-folder" :class="{ selected: statusFilter === folder.status }" :aria-pressed="statusFilter === folder.status" :disabled="deciding" @click="selectFolder(folder.status)">
          <component :is="folder.status === 'PENDING' ? Inbox : FolderClosed" class="h-6 w-6 shrink-0" /><div><span class="block text-sm font-semibold">{{ folder.label }}</span><span class="mt-1 block text-xs text-slate-500">{{ folder.description }}</span></div><span class="ml-auto text-2xl font-bold">{{ summary[folder.count] }}</span>
        </button>
      </div>

      <section class="material-panel" :aria-label="`${materialStatusLabels[statusFilter]}素材列表`">
        <div class="mb-5 flex flex-wrap items-center justify-between gap-3"><h2 class="font-semibold">{{ statusFilter === 'PENDING' ? '待处理素材' : `${materialStatusLabels[statusFilter]}归档` }}</h2><span class="text-xs text-muted-foreground">录用素材保留投稿时的所属分队，归档后仍可调整采编决定。</span></div>
        <p v-if="actionError" class="material-error mb-4" role="alert">{{ actionError }}<Button type="button" variant="outline" size="sm" :disabled="loading || deciding" @click="loadInbox">刷新最新状态</Button></p>
        <div v-if="loading" class="material-state" role="status"><Loader2 class="h-6 w-6 animate-spin" />正在加载素材...</div>
        <div v-else-if="listError" class="material-state" role="alert"><p>{{ listError }}</p><Button type="button" variant="outline" @click="loadInbox">重新加载</Button></div>
        <div v-else class="material-table-scroll" tabindex="0" role="region" aria-label="管理员素材表，可横向滚动"><table class="material-table"><thead><tr><th scope="col">素材 / 类型</th><th scope="col">投稿人 / 分队</th><th scope="col">状态</th><th scope="col">提交时间</th><th scope="col">采编操作</th></tr></thead><tbody>
          <tr v-for="item in items" :key="item.id"><th scope="row" class="max-w-[300px]"><button type="button" class="material-title" :disabled="deciding" @click="openDetail(item.id)">{{ item.title }}</button><p class="mt-2 text-xs font-normal text-muted-foreground">{{ materialKindLabels[item.kind] }} · {{ item.image_urls?.length || 0 }} 张图片</p></th><td><p>{{ item.author_name }}</p><p class="mt-2 text-xs text-muted-foreground">{{ item.team_name }}</p></td><td><span class="material-status" :class="item.status">{{ materialStatusLabels[item.status] }}</span></td><td class="whitespace-nowrap">{{ formatDateTime(item.submitted_time) }}</td><td><div class="flex flex-wrap gap-2"><Button type="button" variant="ghost" size="sm" :disabled="deciding" @click="openDetail(item.id)">查看</Button><Button v-if="item.status !== 'ADOPTED'" type="button" size="sm" :disabled="deciding" @click="decide(item, 'ADOPTED')">{{ item.status === 'PENDING' ? '录用' : '改为录用' }}</Button><Button v-if="item.status !== 'REJECTED'" type="button" variant="outline" size="sm" :disabled="deciding" @click="decide(item, 'REJECTED')">{{ item.status === 'PENDING' ? '不采编' : '改为不采编' }}</Button></div></td></tr>
          <tr v-if="!items.length"><td colspan="5" class="py-12 text-center text-muted-foreground">{{ statusFilter === 'PENDING' ? '暂无待处理素材' : '此归档文件夹暂无素材' }}</td></tr>
        </tbody></table></div>
        <nav class="material-pagination" aria-label="素材收件箱分页"><span>当前筛选共 {{ total }} 份 · 全部文件夹 {{ summary.total_count }} 份</span><div class="flex items-center gap-3"><Button type="button" variant="outline" size="sm" :disabled="loading || deciding || pageNo <= 1" @click="changePage(pageNo - 1)">上一页</Button><span>{{ pageNo }} / {{ totalPages }}</span><Button type="button" variant="outline" size="sm" :disabled="loading || deciding || pageNo >= totalPages" @click="changePage(pageNo + 1)">下一页</Button></div></nav>
      </section>
      <aside class="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-dashed border-slate-300 px-5 py-4 text-sm text-muted-foreground" aria-label="AI 智慧实习对接状态"><span>AI 智慧实习</span><span class="rounded-full bg-slate-100 px-3 py-1 text-xs">暂未接入</span></aside>
    </template>

    <Dialog :open="detailOpen" @update:open="setDetailOpen"><DialogScrollContent class="practice-materials w-[calc(100%_-_2rem)] max-w-[940px] gap-0 overflow-hidden rounded-xl p-0" @escape-key-down="preventDecisionClose" @interact-outside="preventDecisionClose">
      <DialogHeader class="border-b px-6 py-5 pr-12"><DialogTitle>素材采编</DialogTitle><DialogDescription>查看素材后选择采编决定，处理成功后自动打开当前文件夹中的下一份素材。</DialogDescription></DialogHeader>
      <div class="material-dialog-body"><div v-if="detailLoading" class="material-state" role="status"><Loader2 class="h-6 w-6 animate-spin" />正在加载素材详情...</div><div v-else-if="detailError" class="material-state" role="alert"><p>{{ detailError }}</p><Button type="button" variant="outline" @click="openDetail(detailId!)">重新加载</Button></div><template v-else-if="detail"><PracticeMaterialContent :material="detail" /><p v-if="decisionError" class="material-error mt-5" role="alert">{{ decisionError }}<Button type="button" variant="outline" size="sm" :disabled="deciding" @click="openDetail(detail.id)">重新读取最新状态</Button></p></template></div>
      <div class="flex flex-wrap items-center justify-between gap-3 border-t px-6 py-4"><Button type="button" variant="outline" :disabled="deciding" @click="setDetailOpen(false)">返回收件箱</Button><div v-if="detail && !detailLoading" class="flex flex-wrap items-center gap-3"><span v-if="deciding" class="flex items-center gap-2 text-sm text-muted-foreground" role="status"><Loader2 class="h-4 w-4 animate-spin" />正在处理...</span><Button v-if="detail.status !== 'REJECTED'" type="button" variant="outline" :disabled="deciding" @click="decide(detail, 'REJECTED')">{{ detail.status === 'PENDING' ? '不采编' : '改为不采编' }}</Button><Button v-if="detail.status !== 'ADOPTED'" type="button" :disabled="deciding" @click="decide(detail, 'ADOPTED')">{{ detail.status === 'PENDING' ? '录用' : '改为录用' }}</Button></div></div>
    </DialogScrollContent></Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { FolderClosed, Inbox, Loader2, RefreshCw, Search } from 'lucide-vue-next'
import PageHeader from '@/components/PageHeader.vue'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogHeader, DialogScrollContent, DialogTitle } from '@/components/ui/dialog'
import PracticeMaterialContent from '@/components/materials/PracticeMaterialContent.vue'
import '@/components/materials/materials.css'
import { adminFoundationApi, type TeamInfo } from '@/api/adminFoundation'
import { materialKindLabels, materialStatusLabels, practiceMaterialApi, type PracticeMaterialInfo, type PracticeMaterialKind, type PracticeMaterialStatus, type PracticeMaterialSummary } from '@/api/internshipMaterials'
import { useUserStore } from '@/store/user'
import { formatDateTime } from '@/utils/date'
import { toast } from '@/lib/toast'

const route = useRoute()
const userStore = useUserStore()
const canManage = computed(() => ['ADMIN', 'SYSTEM_ADMIN'].includes(userStore.roleCode))
const teams = ref<TeamInfo[]>([])
const teamsLoading = ref(false)
const teamsError = ref('')
const kindFilter = ref<PracticeMaterialKind | 'all'>('all')
const teamFilter = ref('all')
const keyword = ref('')
const statusFilter = ref<PracticeMaterialStatus>('PENDING')
const items = ref<PracticeMaterialInfo[]>([])
const summary = ref<PracticeMaterialSummary>({ pending_count: 0, adopted_count: 0, rejected_count: 0, total_count: 0 })
const folders: Array<{ status: PracticeMaterialStatus; label: string; description: string; count: keyof PracticeMaterialSummary }> = [
  { status: 'PENDING', label: '待处理', description: '新收到的素材', count: 'pending_count' },
  { status: 'ADOPTED', label: '录用文件夹', description: '按投稿所属分队归档', count: 'adopted_count' },
  { status: 'REJECTED', label: '不采编文件夹', description: '保留原始素材与处理记录', count: 'rejected_count' },
]
const loading = ref(false)
const listError = ref('')
const actionError = ref('')
const total = ref(0)
const pageNo = ref(1)
const pageSize = 15
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))
const deciding = ref(false)
let listVersion = 0
let teamsVersion = 0
let alive = true

async function loadTeams() {
  if (!canManage.value) return
  const version = ++teamsVersion
  teamsLoading.value = true; teamsError.value = ''
  try { const result = await adminFoundationApi.getDirectories(); if (alive && version === teamsVersion) teams.value = result.teams }
  catch (error) { if (alive && version === teamsVersion) teamsError.value = error instanceof Error ? error.message : '分队选项加载失败，仍可查看全部分队素材' }
  finally { if (alive && version === teamsVersion) teamsLoading.value = false }
}
async function loadInbox(): Promise<boolean> {
  if (!canManage.value) return false
  const version = ++listVersion
  loading.value = true; listError.value = ''
  const filters = { kind: kindFilter.value === 'all' ? undefined : kindFilter.value, team_id: teamFilter.value === 'all' ? undefined : Number(teamFilter.value), keyword: keyword.value.trim() || undefined }
  try {
    const [page, counts] = await Promise.all([practiceMaterialApi.adminList({ ...filters, status: statusFilter.value, page_no: pageNo.value, page_size: pageSize }), practiceMaterialApi.summary(filters)])
    if (!alive || version !== listVersion) return false
    summary.value = counts; total.value = page.total
    if (pageNo.value > totalPages.value) { pageNo.value = totalPages.value; return await loadInbox() }
    items.value = page.items
    actionError.value = ''
    return true
  } catch (error) { if (alive && version === listVersion) listError.value = error instanceof Error ? error.message : '素材收件箱加载失败，请重试'; return false }
  finally { if (alive && version === listVersion) loading.value = false }
}
function searchInbox() { if (deciding.value) return; pageNo.value = 1; void loadInbox() }
function selectFolder(status: PracticeMaterialStatus) { if (deciding.value) return; statusFilter.value = status; searchInbox() }
function resetFilters() { if (deciding.value) return; kindFilter.value = 'all'; teamFilter.value = 'all'; keyword.value = ''; searchInbox() }
function changePage(page: number) { if (deciding.value) return; pageNo.value = page; void loadInbox() }

const detailOpen = ref(false)
const detailId = ref<number | null>(null)
const detail = ref<PracticeMaterialInfo | null>(null)
const detailLoading = ref(false)
const detailError = ref('')
const decisionError = ref('')
let detailVersion = 0
function setDetailOpen(value: boolean) { if (deciding.value) return; detailOpen.value = value; if (!value) { detailVersion++; detail.value = null } }
function preventDecisionClose(event: Event) { if (deciding.value) event.preventDefault() }
async function openDetail(id: number) {
  const version = ++detailVersion
  detailId.value = id; detailOpen.value = true; detail.value = null; detailLoading.value = true; detailError.value = ''; decisionError.value = ''
  try { const result = await practiceMaterialApi.adminGet(id); if (alive && version === detailVersion && detailOpen.value) detail.value = result }
  catch (error) { if (alive && version === detailVersion) detailError.value = error instanceof Error ? error.message : '素材详情加载失败，请重试' }
  finally { if (alive && version === detailVersion) detailLoading.value = false }
}
async function decide(item: PracticeMaterialInfo, status: Exclude<PracticeMaterialStatus, 'PENDING'>) {
  if (deciding.value || !canManage.value || item.status === status) return
  deciding.value = true; actionError.value = ''; decisionError.value = ''
  const openedVersion = detailVersion
  const fromDetail = detailOpen.value && detailId.value === item.id
  try {
    const result = await practiceMaterialApi.decide(item.id, status, item.version)
    if (!alive) return
    const row = items.value.find(entry => entry.id === item.id)
    if (row) Object.assign(row, result)
    if (fromDetail && openedVersion === detailVersion) detail.value = result
    toast.success(`素材已移入“${materialStatusLabels[result.status]}”文件夹${result.status === 'ADOPTED' ? `，归属${result.team_name}` : ''}`)
    const loaded = await loadInbox()
    if (!alive || !loaded || !fromDetail || openedVersion !== detailVersion) return
    const next = items.value.find(entry => entry.id !== item.id)
    if (next) await openDetail(next.id)
    else { detailOpen.value = false; detail.value = null; detailVersion++ }
  } catch (error) {
    if (!alive) return
    const message = error instanceof Error ? error.message : '采编决定保存失败，请重试'
    actionError.value = message
    if (fromDetail && openedVersion === detailVersion) decisionError.value = message
  } finally { if (alive) deciding.value = false }
}
watch(() => route.query.kind, value => {
  kindFilter.value = value === 'MICRO' || value === 'LIGHT' ? value : 'all'
  pageNo.value = 1; statusFilter.value = 'PENDING'; detailVersion++; detailOpen.value = false; detail.value = null
  void loadInbox()
}, { immediate: true })
onMounted(loadTeams)
onBeforeUnmount(() => { alive = false; listVersion++; teamsVersion++; detailVersion++ })
</script>

<style scoped>
.archive-folders { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; }
.archive-folder { display: flex; align-items: center; gap: 14px; border: 1px solid #e2e8f0; border-radius: 12px; padding: 20px; background: white; text-align: left; color: #64748b; }
.archive-folder.selected { border-color: var(--primary-color); background: #f0fdf4; color: #047857; box-shadow: 0 0 0 1px var(--primary-color); }
.archive-folder:focus-visible { outline: 2px solid var(--primary-color); outline-offset: 4px; }
@media (max-width: 1050px) { .archive-folders { grid-template-columns: 1fr; gap: 10px; }.archive-folder { padding: 16px; } }
</style>
