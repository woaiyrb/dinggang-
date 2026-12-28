<template>
  <Dialog :open="open" @update:open="updateOpen">
    <DialogScrollContent class="w-[calc(100%_-_2rem)] max-w-[1080px] gap-0 overflow-hidden rounded-xl p-0" @escape-key-down="preventCloseWhileSubmitting" @interact-outside="preventCloseWhileSubmitting">
      <DialogHeader class="border-b px-5 py-5 pr-12 sm:px-6">
        <DialogTitle>{{ announcement?.title || selectedHistory?.announcement_title || '活动投稿' }}</DialogTitle>
        <DialogDescription>按活动要求提交文字稿件，分队和学生姓名由当前账号自动识别。</DialogDescription>
      </DialogHeader>

      <div class="submission-body" :aria-busy="initializing || submitting">
        <div v-if="initializing" class="state-panel" role="status">
          <Loader2 class="h-6 w-6 animate-spin" aria-hidden="true" />正在加载活动和账号信息...
        </div>
        <div v-else-if="loadError" class="state-panel" role="alert">
          <p>{{ loadError }}</p>
          <Button type="button" variant="outline" @click="initialize()">重新加载</Button>
          <Button v-if="isStudent" type="button" variant="outline" @click="initialize('mine')">查看我的投稿</Button>
        </div>
        <div v-else-if="!isStudent" class="state-panel">当前账号不属于学生账号，无法使用活动投稿。</div>
        <template v-else-if="announcement || activeTab === 'mine'">
          <nav class="submission-tabs" aria-label="活动投稿功能">
            <button type="button" :class="{ active: activeTab === 'submit' }" :aria-current="activeTab === 'submit' ? 'page' : undefined" :disabled="submitting" @click="showSubmit">我要投稿</button>
            <button type="button" :class="{ active: activeTab === 'mine' }" :aria-current="activeTab === 'mine' ? 'page' : undefined" :disabled="submitting" @click="showMine">我的投稿</button>
          </nav>

          <div v-if="activeTab === 'submit' && announcement" class="space-y-5">
            <section v-if="receipt" class="space-y-4" aria-label="投稿回执">
              <div class="receipt-message" role="status">
                <CheckCircle2 class="h-5 w-5 shrink-0" aria-hidden="true" />
                <div><strong>投稿成功，稿件已保存</strong><p>回执编号：{{ receipt.id }}。可在“我的投稿”中再次查看。</p></div>
              </div>
              <AnnouncementManuscript :submission="receipt" />
              <div class="form-actions">
                <Button type="button" variant="outline" @click="showMine">查看我的投稿</Button>
                <Button v-if="announcement.submission_enabled" type="button" @click="startAnother">再投一篇</Button>
              </div>
            </section>

            <template v-else>
              <p v-if="!announcement.submission_enabled" class="notice" role="status">本活动当前已停止收稿，已提交的稿件仍可在“我的投稿”查看。</p>
              <section v-if="announcement.submission_requirements" class="requirements" aria-label="投稿格式要求">
                <h3>投稿格式要求</h3>
                <p>{{ announcement.submission_requirements }}</p>
              </section>
              <form class="space-y-5" @submit.prevent="submitManuscript">
                <fieldset :disabled="submitting || !announcement.submission_enabled" class="space-y-5">
                  <legend class="sr-only">活动投稿表单</legend>
                  <div class="identity-grid">
                    <label class="field activity-field">活动名称<input :value="announcement.title" readonly /></label>
                    <label class="field">分队<input :value="identity?.team_name || '未绑定分队'" readonly /></label>
                    <label class="field">学生姓名<input :value="studentName" readonly /></label>
                  </div>
                  <p class="identity-note">账号身份不可修改，提交后将随稿件一同保存。</p>
                  <label class="field">稿件标题<span class="required-hint">必填</span><input v-model="title" maxlength="120" required placeholder="请输入稿件标题（最多 120 字）" /><span class="field-count">{{ title.length }} / 120</span></label>
                  <label class="field">正文<span class="required-hint">必填</span><textarea v-model="content" rows="12" maxlength="20000" required placeholder="请输入纯文本正文，按段落换行。稿件将采用统一格式排版。"></textarea><span class="field-count">{{ content.length }} / 20000</span></label>
                </fieldset>
                <p v-if="submitError" class="error-message" role="alert">{{ submitError }}</p>
                <div class="form-actions">
                  <Button type="button" variant="outline" :disabled="submitting" @click="previewVisible = !previewVisible">{{ previewVisible ? '收起排版预览' : '查看排版预览' }}</Button>
                  <Button type="submit" :disabled="submitting || !announcement.submission_enabled">
                    <Loader2 v-if="submitting" class="mr-2 h-4 w-4 animate-spin" aria-hidden="true" />{{ submitting ? '正在提交...' : '提交稿件' }}
                  </Button>
                </div>
                <p v-if="submitting" class="identity-note" role="status">正在保存稿件，请稍候。</p>
              </form>
              <section v-if="previewVisible" class="space-y-3" aria-label="固定排版预览">
                <h3 class="section-title">固定排版预览</h3>
                <AnnouncementManuscript :submission="previewSubmission" />
              </section>
            </template>
          </div>

          <section v-else class="space-y-4" aria-label="我的投稿记录">
            <div class="history-heading"><h3 class="section-title">我的投稿 <span v-if="!historyLoading">（{{ historyTotal }} 篇）</span></h3><Button type="button" variant="outline" size="sm" :disabled="historyLoading" @click="loadMine(historyPage)">刷新</Button></div>
            <div v-if="historyLoading" class="state-panel" role="status"><Loader2 class="h-5 w-5 animate-spin" aria-hidden="true" />正在加载投稿记录...</div>
            <div v-else-if="historyError" class="state-panel" role="alert"><p>{{ historyError }}</p><Button type="button" variant="outline" @click="loadMine(historyPage)">重新加载</Button></div>
            <div v-else-if="!historyItems.length" class="state-panel">你还没有向本活动提交稿件。</div>
            <template v-else>
              <div class="history-list">
                <button v-for="item in historyItems" :key="item.id" type="button" class="history-item" :class="{ selected: selectedHistory?.id === item.id }" :aria-pressed="selectedHistory?.id === item.id" @click="selectedHistory = item">
                  <span class="history-title">{{ item.title }}</span><span>{{ formatDateTime(item.submitted_time) }} · 回执 {{ item.id }}</span>
                </button>
              </div>
              <nav v-if="historyTotal > historyPageSize" class="history-pagination" aria-label="我的投稿分页">
                <Button type="button" variant="outline" size="sm" :disabled="historyPage <= 1" @click="loadMine(historyPage - 1)">上一页</Button><span>第 {{ historyPage }} / {{ historyPageCount }} 页</span><Button type="button" variant="outline" size="sm" :disabled="historyPage >= historyPageCount" @click="loadMine(historyPage + 1)">下一页</Button>
              </nav>
              <AnnouncementManuscript v-if="selectedHistory" :submission="selectedHistory" />
            </template>
          </section>
        </template>
      </div>
      <DialogFooter class="border-t px-5 py-4 sm:px-6"><Button type="button" variant="outline" :disabled="submitting" @click="updateOpen(false)">关闭</Button></DialogFooter>
    </DialogScrollContent>
  </Dialog>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { CheckCircle2, Loader2 } from 'lucide-vue-next'
import { userAuthApi, type AuthUserInfo } from '@/api/auth'
import type { PlatformAnnouncementInfo } from '@/api/content'
import { announcementSubmissionApi, type AnnouncementSubmissionInfo } from '@/api/announcementSubmissions'
import { getStoredUser } from '@/utils/session'
import { formatDateTime } from '@/utils/date'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogScrollContent, DialogTitle } from '@/components/ui/dialog'
import AnnouncementManuscript from './AnnouncementManuscript.vue'

const props = defineProps<{ open: boolean; announcementId: number | null; initialTab?: 'submit' | 'mine' }>()
const emit = defineEmits<{ 'update:open': [value: boolean]; submitted: [submission: AnnouncementSubmissionInfo] }>()
const announcement = ref<PlatformAnnouncementInfo | null>(null)
const identity = ref<AuthUserInfo | null>(getStoredUser())
const initializing = ref(false)
const loadError = ref('')
const activeTab = ref<'submit' | 'mine'>('submit')
const title = ref('')
const content = ref('')
const previewVisible = ref(false)
const submitting = ref(false)
const submitError = ref('')
const receipt = ref<AnnouncementSubmissionInfo | null>(null)
const historyLoading = ref(false)
const historyError = ref('')
const historyItems = ref<AnnouncementSubmissionInfo[]>([])
const selectedHistory = ref<AnnouncementSubmissionInfo | null>(null)
const historyPage = ref(1)
const historyPageSize = 5
const historyTotal = ref(0)
let requestVersion = 0
let historyRequestVersion = 0
let restoringDraft = false
let submissionKey: string | null = null
const drafts = new Map<string, { title: string; content: string; key: string | null }>()
const receipts = new Map<string, AnnouncementSubmissionInfo>()
const isStudent = computed(() => Boolean(identity.value && ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN'].includes(identity.value.role_code)))
const studentName = computed(() => identity.value?.nickname || identity.value?.username || '未识别')
const draftId = computed(() => `${identity.value?.id || 0}:${props.announcementId || 0}`)
const historyPageCount = computed(() => Math.max(1, Math.ceil(historyTotal.value / historyPageSize)))
const previewSubmission = computed<AnnouncementSubmissionInfo>(() => ({
  id: 0,
  announcement_id: announcement.value?.id || 0,
  announcement_title: announcement.value?.title || '',
  student_id: identity.value?.id || 0,
  student_name: studentName.value,
  team_id: identity.value?.team_id || 0,
  team_name: identity.value?.team_name || '未绑定分队',
  title: title.value.trim() || '稿件标题',
  content: content.value.trim() || '正文内容将在此按统一格式排版。',
  is_read: false,
  submitted_time: '',
}))

function updateOpen(value: boolean) {
  if (!value && submitting.value) return
  emit('update:open', value)
}

function preventCloseWhileSubmitting(event: Event) {
  if (submitting.value) event.preventDefault()
}

function rememberDraft() {
  drafts.set(draftId.value, { title: title.value, content: content.value, key: submissionKey })
}

function restoreDraft() {
  const draft = drafts.get(draftId.value)
  restoringDraft = true
  title.value = draft?.title || ''
  content.value = draft?.content || ''
  submissionKey = draft?.key || null
  restoringDraft = false
  receipt.value = receipts.get(draftId.value) || null
}

watch([title, content], () => {
  if (restoringDraft) return
  submissionKey = null
  submitError.value = ''
  rememberDraft()
}, { flush: 'sync' })

async function initialize(tabOverride?: 'submit' | 'mine') {
  const version = ++requestVersion
  historyRequestVersion += 1
  historyLoading.value = false
  if (!props.open || !props.announcementId) return
  const announcementId = props.announcementId
  initializing.value = true
  loadError.value = ''
  submitError.value = ''
  announcement.value = null
  receipt.value = null
  historyItems.value = []
  selectedHistory.value = null
  historyTotal.value = 0
  previewVisible.value = false
  activeTab.value = tabOverride || props.initialTab || 'submit'
  try {
    const [activity, user] = await Promise.all([
      activeTab.value === 'mine' ? Promise.resolve(null) : announcementSubmissionApi.getAnnouncement(announcementId),
      userAuthApi.me(),
    ])
    if (version !== requestVersion || !props.open) return
    announcement.value = activity
    identity.value = user
    restoreDraft()
    if (activeTab.value === 'mine' && isStudent.value) void loadMine(1)
  } catch (error) {
    if (version !== requestVersion || !props.open) return
    loadError.value = error instanceof Error ? error.message : '无法加载活动和账号信息，请重试。'
  } finally {
    if (version === requestVersion) initializing.value = false
  }
}

async function loadMine(page = 1) {
  if (!props.open || !props.announcementId || !isStudent.value) return
  const activityId = props.announcementId
  const version = ++historyRequestVersion
  historyLoading.value = true
  historyError.value = ''
  try {
    const result = await announcementSubmissionApi.listMine(activityId, { page_no: page, page_size: historyPageSize })
    if (version !== historyRequestVersion || !props.open || props.announcementId !== activityId) return
    historyItems.value = result.items || []
    historyTotal.value = result.total || 0
    historyPage.value = result.page_no || page
    selectedHistory.value = historyItems.value.find(item => item.id === selectedHistory.value?.id) || historyItems.value[0] || null
  } catch (error) {
    if (version === historyRequestVersion && props.open) historyError.value = error instanceof Error ? error.message : '投稿记录加载失败，请重试。'
  } finally {
    if (version === historyRequestVersion) historyLoading.value = false
  }
}

function showMine() {
  if (submitting.value) return
  activeTab.value = 'mine'
  void loadMine(1)
}

function showSubmit() {
  if (submitting.value) return
  if (!announcement.value) { void initialize('submit'); return }
  activeTab.value = 'submit'
}

function startAnother() {
  receipt.value = null
  receipts.delete(draftId.value)
  title.value = ''
  content.value = ''
  submissionKey = null
  submitError.value = ''
  previewVisible.value = false
}

function createSubmissionKey() {
  if (typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  return Array.from(crypto.getRandomValues(new Uint8Array(16)), value => value.toString(16).padStart(2, '0')).join('')
}

async function submitManuscript() {
  if (submitting.value || initializing.value || !announcement.value?.submission_enabled || !isStudent.value) return
  const plainTitle = title.value.trim()
  const plainContent = content.value.trim()
  if (!plainTitle || !plainContent) {
    submitError.value = '请填写稿件标题和正文。'
    return
  }
  if (plainTitle.length > 120 || plainContent.length > 20000) {
    submitError.value = '标题不能超过 120 字，正文不能超过 20000 字。'
    return
  }
  const activityId = announcement.value.id
  const savedDraftId = draftId.value
  submitting.value = true
  submitError.value = ''
  try {
    submissionKey ||= createSubmissionKey()
    rememberDraft()
    const result = await announcementSubmissionApi.submit(activityId, { title: plainTitle, content: plainContent, submission_key: submissionKey })
    receipts.set(savedDraftId, result)
    drafts.delete(savedDraftId)
    if (props.open && props.announcementId === activityId) receipt.value = result
    emit('submitted', result)
  } catch (error) {
    if (props.open && props.announcementId === activityId) submitError.value = error instanceof Error ? error.message : '提交未完成，请重试；同一稿件重试不会重复保存。'
  } finally {
    submitting.value = false
  }
}

watch(() => [props.open, props.announcementId] as const, () => initialize(), { immediate: true })
onBeforeUnmount(() => { requestVersion += 1; historyRequestVersion += 1 })
</script>

<style scoped lang="scss">
.submission-body { max-height: 72vh; overflow-y: auto; padding: 20px 24px 24px; }
.state-panel { display: flex; min-height: 180px; align-items: center; justify-content: center; flex-direction: column; gap: 14px; color: #6b7280; text-align: center; }
.submission-tabs { display: flex; gap: 12px; margin-bottom: 24px; border-bottom: 1px solid #e5e7eb; }
.submission-tabs button { padding: 10px 4px; border-bottom: 2px solid transparent; color: #6b7280; font-weight: 600; }
.submission-tabs button.active { color: var(--primary-color); border-bottom-color: var(--primary-color); }
.submission-tabs button:focus-visible, .history-item:focus-visible { outline: 2px solid var(--primary-color); outline-offset: 2px; border-radius: 4px; }
.requirements { padding: 16px; border: 1px solid #dbeafe; border-radius: 8px; background: #f8fbff; }
.requirements h3, .section-title { font-size: 15px; font-weight: 600; color: #1f2937; }
.requirements p { margin-top: 8px; white-space: pre-wrap; overflow-wrap: anywhere; font-size: 14px; line-height: 1.8; color: #374151; }
.identity-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.activity-field { grid-column: 1 / -1; }
.field { position: relative; display: flex; flex-wrap: wrap; gap: 8px; color: #374151; font-size: 14px; font-weight: 500; }
.field input, .field textarea { display: block; width: 100%; border: 1px solid #d1d5db; border-radius: 7px; background: #fff; padding: 10px 12px; font-size: 14px; line-height: 1.6; font-weight: 400; color: #111827; }
.field input:focus-visible, .field textarea:focus-visible { outline: 2px solid var(--primary-color); outline-offset: 1px; }
.field input[readonly] { background: #f9fafb; color: #6b7280; }
.field textarea { resize: vertical; min-height: 200px; max-height: 500px; }
.field-count { width: 100%; text-align: right; color: #6b7280; font-size: 12px; font-weight: 400; }
.required-hint { color: #9ca3af; font-size: 12px; font-weight: 400; }
.identity-note { color: #6b7280; font-size: 12px; line-height: 1.6; }
.form-actions, .history-heading, .history-pagination { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; }
.form-actions { justify-content: flex-end; }
.history-heading { justify-content: space-between; }
.history-pagination { justify-content: center; color: #6b7280; font-size: 13px; }
.history-list { display: grid; gap: 8px; }
.history-item { display: flex; flex-direction: column; gap: 6px; padding: 12px 14px; border: 1px solid #e5e7eb; border-radius: 8px; background: #fff; text-align: left; color: #6b7280; font-size: 12px; }
.history-item.selected { border-color: var(--primary-color); background: var(--primary-color-light); }
.history-title { color: #111827; font-size: 14px; font-weight: 600; overflow-wrap: anywhere; }
.receipt-message { display: flex; align-items: flex-start; gap: 10px; padding: 16px; border-radius: 8px; background: #ecfdf5; color: #047857; }
.receipt-message p { margin-top: 4px; font-size: 13px; }
.notice { padding: 12px 14px; background: #fff7ed; border-radius: 8px; color: #9a3412; font-size: 14px; line-height: 1.7; }
.error-message { color: #b91c1c; font-size: 14px; line-height: 1.6; }
@media (max-width: 640px) { .submission-body { padding: 16px; } .identity-grid { grid-template-columns: 1fr; } .form-actions { align-items: stretch; flex-direction: column; } }
</style>
