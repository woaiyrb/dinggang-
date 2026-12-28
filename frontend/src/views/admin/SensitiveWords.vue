<template>
  <div class="sensitive-words animate-fade-in-up">
    <page-header title="敏感词库" subtitle="维护投稿内容检测使用的敏感词、语义规则、修改建议与启停状态" />

    <div class="grid grid-cols-1 md:grid-cols-3 gap-[18px] mb-5">
      <div class="flex flex-col justify-center min-h-[92px] p-[18px_22px] border border-[#e7ebf0] rounded-[10px] bg-white shadow-[0_10px_26px_rgba(15,23,42,0.03)]">
        <span class="text-[13px] text-gray-500">词库总量</span>
        <strong class="mt-2 text-[30px] font-extrabold text-gray-900 leading-none">{{ total }}</strong>
      </div>
      <div class="flex flex-col justify-center min-h-[92px] p-[18px_22px] border border-[#e7ebf0] rounded-[10px] bg-white shadow-[0_10px_26px_rgba(15,23,42,0.03)]">
        <span class="text-[13px] text-gray-500">全库启用</span>
        <strong class="mt-2 text-[30px] font-extrabold text-green-600 leading-none">{{ totalEnabled }}</strong>
      </div>
      <div class="flex flex-col justify-center min-h-[92px] p-[18px_22px] border border-[#e7ebf0] rounded-[10px] bg-white shadow-[0_10px_26px_rgba(15,23,42,0.03)]">
        <span class="text-[13px] text-gray-500">全库停用</span>
        <strong class="mt-2 text-[30px] font-extrabold text-orange-500 leading-none">{{ totalDisabled }}</strong>
      </div>
    </div>

    <div class="flex items-center justify-between mb-4 mt-6">
      <div class="flex flex-wrap items-center gap-2">
        <div class="relative w-[320px]">
          <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground pointer-events-none" />
          <Input v-model="keyword" placeholder="搜索敏感词、语义规则或修改建议" class="pl-9 pr-9 h-[38px]" @keyup.enter="handleSearch" />
          <button
            v-if="keyword"
            class="absolute right-2 top-1/2 -translate-y-1/2 p-0.5 rounded-sm text-muted-foreground hover:text-foreground transition-colors"
            @click="keyword = ''; handleSearch()"
          >
            <X class="w-4 h-4" />
          </button>
        </div>
        <Button variant="outline" class="h-[38px]" @click="handleSearch">
          <Search class="w-4 h-4 mr-1" />搜索
        </Button>
        <Button variant="outline" class="h-[38px]" @click="loadWords">
          <RefreshCw class="w-4 h-4 mr-1" />刷新
        </Button>
        <span class="text-sm text-[#374151] whitespace-nowrap ml-2">状态：</span>
        <Select :model-value="statusFilter" @update:model-value="onStatusFilterChange">
          <SelectTrigger class="w-[140px] h-[38px]">
            <SelectValue placeholder="全部状态" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem :value="ALL_STATUS_VALUE">全部状态</SelectItem>
            <SelectItem value="1">已启用</SelectItem>
            <SelectItem value="0">已停用</SelectItem>
          </SelectContent>
        </Select>
      </div>
      <div class="flex items-center gap-2">
        <Button
          variant="outline"
          class="h-[38px] border-green-200 text-green-600 hover:bg-green-50 hover:text-green-700"
          :disabled="loading || bulkUpdating"
          @click="updateAllStatus(1)"
        >
          <Loader2 v-if="bulkAction === 1" class="w-4 h-4 mr-1 animate-spin" />
          <Unlock v-else class="w-4 h-4 mr-1" />{{ bulkAction === 1 ? '开启中' : '一键开启' }}
        </Button>
        <Button
          variant="outline"
          class="h-[38px] border-orange-200 text-orange-600 hover:bg-orange-50 hover:text-orange-700"
          :disabled="loading || bulkUpdating"
          @click="updateAllStatus(0)"
        >
          <Loader2 v-if="bulkAction === 0" class="w-4 h-4 mr-1 animate-spin" />
          <Lock v-else class="w-4 h-4 mr-1" />{{ bulkAction === 0 ? '关闭中' : '一键关闭' }}
        </Button>
        <Button class="h-[38px]" @click="openEditor()">
          <Plus class="w-4 h-4 mr-1" />新增敏感词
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
              <th class="py-4 px-6 text-left w-[38%]">敏感词/语义规则</th>
              <th class="py-4 px-6 text-left w-[32%]">修改建议</th>
              <th class="py-4 px-4 w-[20%] text-center">状态</th>
              <th class="py-4 px-4 w-[10%] text-center">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in words" :key="row.id" class="border-b hover:bg-[#f9fafb] transition-colors text-center">
              <td class="py-4 px-6 text-left font-medium whitespace-pre-wrap break-words leading-6">{{ row.word }}</td>
              <td class="py-4 px-6 text-left whitespace-pre-wrap break-words leading-6">
                <span v-if="row.replacement">{{ row.replacement }}</span>
                <span v-else class="text-gray-400">未设置</span>
              </td>
              <td class="py-4 px-4 text-center">
                <span
                  class="inline-flex items-center h-[26px] px-[10px] rounded-full text-xs font-bold"
                  :class="row.status === 1 ? 'bg-[#daf9e6] text-[#16a34a]' : 'bg-[#fff1d9] text-[#f09600]'"
                >
                  {{ row.status === 1 ? '已启用' : '已停用' }}
                </span>
              </td>
              <td class="py-4 px-4">
                <div class="flex justify-center gap-2">
                  <Button variant="outline" size="icon-sm" title="编辑" @click="openEditor(row)">
                    <Pencil class="w-4 h-4" />
                  </Button>
                  <Button variant="outline" size="icon-sm" :class="row.status === 1 ? 'text-orange-600 border-orange-200 hover:bg-orange-50' : 'text-green-600 border-green-200 hover:bg-green-50'" :title="row.status === 1 ? '停用' : '启用'" @click="toggleStatus(row)">
                    <Lock v-if="row.status === 1" class="w-4 h-4" />
                    <Unlock v-else class="w-4 h-4" />
                  </Button>
                  <Button variant="outline" size="icon-sm" title="删除" class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700" @click="removeWord(row)">
                    <Trash2 class="w-4 h-4" />
                  </Button>
                </div>
              </td>
            </tr>
            <tr v-if="!words.length">
              <td colspan="4" class="py-12 text-center text-muted-foreground">暂无数据</td>
            </tr>
          </tbody>
        </table>

        <div class="flex items-center justify-between p-4 border-t bg-white">
          <div class="text-sm text-muted-foreground min-w-[120px]">
            共 {{ total }} 条
          </div>
          <div class="flex-1 flex items-center justify-center gap-2">
            <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changePage(pageNo - 1)" :disabled="pageNo <= 1">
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
            <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changePage(pageNo + 1)" :disabled="pageNo >= totalPages">
              <ChevronRight class="w-4 h-4" />
            </Button>
          </div>
          <div class="flex items-center space-x-2 min-w-[120px] justify-end">
            <span class="text-sm text-muted-foreground">显示条数</span>
            <Select :model-value="String(pageSize)" @update:model-value="onPageSizeChange">
              <SelectTrigger class="w-[100px] h-8">
                <SelectValue placeholder="10条/页" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem :value="'10'">10条/页</SelectItem>
                <SelectItem :value="'20'">20条/页</SelectItem>
                <SelectItem :value="'50'">50条/页</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </div>
      </div>
    </div>

    <Dialog v-model:open="editorVisible">
      <DialogContent class="sm:max-w-[520px]">
        <DialogHeader>
          <DialogTitle>{{ form.id ? '编辑敏感词/语义规则' : '新增敏感词/语义规则' }}</DialogTitle>
        </DialogHeader>
        <div class="grid gap-4 py-2">
          <div class="grid gap-2">
            <Label>敏感词/语义规则 <span class="text-red-500">*</span></Label>
            <textarea
              v-model="form.word"
              maxlength="1000"
              rows="5"
              class="min-h-[118px] w-full rounded-md border border-input bg-background px-3 py-2 text-sm leading-6 shadow-sm transition-colors placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50"
              placeholder="例如：稿件不得出现宣扬、鼓励、组织、参与赌博或博彩牟利的内容"
            />
            <span class="text-xs text-muted-foreground text-right">{{ (form.word || '').length }}/1000</span>
          </div>
          <div class="grid gap-2">
            <Label>修改建议</Label>
            <textarea
              :value="form.replacement || ''"
              maxlength="1000"
              rows="4"
              class="min-h-[96px] w-full rounded-md border border-input bg-background px-3 py-2 text-sm leading-6 shadow-sm transition-colors placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50"
              placeholder="例如：请删除赌博、博彩、下注、牟利等相关内容，改为健康、积极、合规的表达"
              @input="form.replacement = String(($event.target as HTMLTextAreaElement).value || '')"
            />
            <span class="text-xs text-muted-foreground text-right">{{ (form.replacement || '').length }}/1000</span>
          </div>
          <div class="flex items-center gap-3">
            <Label>状态</Label>
            <Switch :checked="formEnabled" @update:checked="formEnabled = Boolean($event)" />
            <span class="text-sm text-muted-foreground">{{ formEnabled ? '启用' : '停用' }}</span>
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="editorVisible = false">取消</Button>
          <Button :disabled="saving" @click="saveWord">
            <Loader2 v-if="saving" class="w-4 h-4 animate-spin mr-1" />
            保存
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  Loader2, RefreshCw, Plus, Search, Pencil, Trash2, Lock, Unlock, X, ChevronLeft, ChevronRight,
} from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import PageHeader from '@/components/PageHeader.vue'
import {
  adminFoundationApi,
  type SensitiveWordInfo,
  type SensitiveWordRequest,
} from '@/api/adminFoundation'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
} from '@/components/ui/dialog'
import { Switch } from '@/components/ui/switch'

const loading = ref(false)
const saving = ref(false)
const bulkUpdating = ref(false)
const bulkAction = ref<0 | 1 | null>(null)
const words = ref<SensitiveWordInfo[]>([])
const keyword = ref('')
const ALL_STATUS_VALUE = 'all'
const statusFilter = ref(ALL_STATUS_VALUE)
const pageNo = ref(1)
const pageSize = ref(10)
const maxPageSize = 50
const total = ref(0)
const totalEnabled = ref(0)
const totalDisabled = ref(0)
const editorVisible = ref(false)
const form = ref<Partial<SensitiveWordInfo>>({
  word: '',
  replacement: '',
  status: 1,
})

const jumpPage = ref('1')

const formEnabled = computed({
  get: () => form.value.status !== 0,
  set: value => { form.value.status = value ? 1 : 0 },
})

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))

const normalizeStatusValue = (status: unknown): 0 | 1 => (Number(status) === 1 ? 1 : 0)

const normalizeWord = (item: SensitiveWordInfo): SensitiveWordInfo => ({
  ...item,
  status: normalizeStatusValue(item.status),
})

const loadStatusSummary = async () => {
  const [enabledResult, disabledResult] = await Promise.all([
    adminFoundationApi.getSensitiveWords({ page_no: 1, page_size: 1, status: 1 }),
    adminFoundationApi.getSensitiveWords({ page_no: 1, page_size: 1, status: 0 }),
  ])
  totalEnabled.value = Number(enabledResult?.total || 0)
  totalDisabled.value = Number(disabledResult?.total || 0)
}

const loadWords = async () => {
  loading.value = true
  try {
    const safePageSize = Math.min(pageSize.value, maxPageSize)
    if (safePageSize !== pageSize.value) {
      pageSize.value = safePageSize
    }
    const [result] = await Promise.all([
      adminFoundationApi.getSensitiveWords({
        page_no: pageNo.value,
        page_size: safePageSize,
        keyword: keyword.value.trim() || undefined,
        status: statusFilter.value === ALL_STATUS_VALUE ? undefined : Number(statusFilter.value),
      }),
      loadStatusSummary(),
    ])
    const items = Array.isArray(result?.items)
      ? result.items
      : Array.isArray(result)
        ? result
        : []
    words.value = items.slice(0, safePageSize).map(normalizeWord)
    total.value = Number(result?.total ?? items.length)
    jumpPage.value = String(pageNo.value)
  } finally {
    loading.value = false
  }
}

const changePage = (p: number) => {
  if (p < 1 || p > totalPages.value || p === pageNo.value) return
  pageNo.value = p
  loadWords()
}

const handleJumpPage = () => {
  const p = Number(jumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > totalPages.value) {
    jumpPage.value = String(pageNo.value)
    return
  }
  changePage(p)
}

const handleSearch = () => {
  pageNo.value = 1
  loadWords()
}

const onStatusFilterChange = (val: unknown) => {
  statusFilter.value = String(val)
  handleSearch()
}

const handlePageSizeChange = () => {
  pageNo.value = 1
  loadWords()
}

const onPageSizeChange = (val: unknown) => {
  pageSize.value = Number(val)
  handlePageSizeChange()
}

const openEditor = (row?: SensitiveWordInfo) => {
  form.value = row
    ? { ...row }
    : { word: '', replacement: '', status: 1 }
  editorVisible.value = true
}

const buildPayload = (): SensitiveWordRequest => ({
  word: form.value.word?.trim() || '',
  replacement: form.value.replacement?.trim() || null,
  status: form.value.status == null ? 1 : normalizeStatusValue(form.value.status),
})

const saveWord = async () => {
  const payload = buildPayload()
  if (!payload.word) {
    toast.warning('请填写敏感词或语义规则')
    return
  }
  if (payload.word.length > 1000) {
    toast.warning('规则内容不能超过 1000 字')
    return
  }
  if (payload.replacement && payload.replacement.length > 1000) {
    toast.warning('修改建议不能超过 1000 字')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await adminFoundationApi.updateSensitiveWord(form.value.id, payload)
    } else {
      await adminFoundationApi.createSensitiveWord(payload)
    }
    toast.success('规则已保存')
    editorVisible.value = false
    await loadWords()
  } finally {
    saving.value = false
  }
}

const toggleStatus = async (row: SensitiveWordInfo) => {
  const nextStatus = normalizeStatusValue(row.status) === 1 ? 0 : 1
  await adminFoundationApi.updateSensitiveWordStatus(row.id, nextStatus)
  row.status = nextStatus
  await loadStatusSummary()
  toast.success(nextStatus === 1 ? '规则已启用' : '规则已停用')
}

const updateAllStatus = async (status: 0 | 1) => {
  const actionText = status === 1 ? '开启' : '关闭'
  try {
    await confirm(
      `确认一键${actionText}全部规则吗？该操作会影响投稿和评论的内容审核。`,
      `一键${actionText}规则`,
      { confirmButtonText: `确认${actionText}`, cancelButtonText: '取消' },
    )
    bulkUpdating.value = true
    bulkAction.value = status
    toast.info(`正在一键${actionText}全部规则`)
    await adminFoundationApi.updateAllSensitiveWordsStatus(status)
    words.value = words.value.map(item => ({ ...item, status }))
    const allCount = Math.max(total.value, totalEnabled.value + totalDisabled.value)
    totalEnabled.value = status === 1 ? allCount : 0
    totalDisabled.value = status === 0 ? allCount : 0
    statusFilter.value = ALL_STATUS_VALUE
    pageNo.value = 1
    await loadWords()
    toast.success(`已一键${actionText}全部规则`)
  } catch (error) {
    if (error !== 'cancel') {
      const message = error instanceof Error ? error.message : `一键${actionText}规则失败`
      toast.error(message)
    }
  } finally {
    bulkUpdating.value = false
    bulkAction.value = null
  }
}

const removeWord = async (row: SensitiveWordInfo) => {
  try {
    await confirm(`确认删除规则"${row.word}"吗？`, '删除规则')
    await adminFoundationApi.deleteSensitiveWord(row.id)
    toast.success('规则已删除')
    await loadWords()
  } catch (error) {
    if (error !== 'cancel') throw error
  }
}

onMounted(loadWords)
</script>

<style scoped lang="scss">
.sensitive-words {
  color: #111827;

  :deep(.page-header) {
    margin-bottom: 28px;
  }
}
</style>
