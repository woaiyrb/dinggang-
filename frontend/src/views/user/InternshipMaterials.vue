<template>
  <div class="practice-materials space-y-5">
    <PageHeader :title="kindLabel" :subtitle="kind === 'MICRO' ? '记录实习中的感受、见闻与故事，为宣传采编提供文字素材。' : '用图片记录实习现场，补充故事背景，为宣传采编提供影像素材。'" />
    <div v-if="!canSubmit" class="material-note" role="alert">仅学生和教师账号可以提交实习素材。</div>
    <template v-else>
      <div class="flex flex-wrap gap-3" aria-label="素材功能">
        <Button type="button" :variant="tab === 'submit' ? 'default' : 'outline'" :disabled="submitting" :aria-pressed="tab === 'submit'" @click="tab = 'submit'">提交素材</Button>
        <Button type="button" :variant="tab === 'mine' ? 'default' : 'outline'" :disabled="submitting" :aria-pressed="tab === 'mine'" @click="showMine">我的记录</Button>
      </div>
      <section v-if="tab === 'submit'" class="material-panel">
        <template v-if="receipt">
          <div class="mb-6 rounded-xl bg-emerald-50 p-5 text-emerald-800" role="status"><h2 class="flex items-center gap-2 font-semibold"><CheckCircle2 class="h-5 w-5" />素材提交成功</h2><p class="mt-2 text-sm">已送达管理员收件箱。可在“我的记录”查看处理结果。</p></div>
          <PracticeMaterialContent :material="receipt" />
          <div class="mt-6 flex flex-wrap gap-3"><Button type="button" @click="startAnother">继续提交</Button><Button type="button" variant="outline" @click="showMine">查看我的记录</Button></div>
        </template>
        <div v-else-if="initializing" class="material-state" role="status"><Loader2 class="h-6 w-6 animate-spin" />正在识别账号与所属分队...</div>
        <div v-else-if="initError" class="material-state" role="alert"><p>{{ initError }}</p><Button type="button" variant="outline" @click="initialize">重新加载</Button></div>
        <form v-else @submit.prevent="submitMaterial">
          <div class="material-note mb-6"><p class="font-semibold text-slate-800">投稿人：{{ identity?.nickname || identity?.username }}（{{ identity?.username }}）</p><p>素材由管理员采编处理。请填写真实、清楚的时间、地点、人物和具体事件。</p></div>
          <div v-if="!teams.length" class="material-error mb-5" role="alert">当前没有可投稿的启用分队，请联系负责教师或管理员设置分队。<Button type="button" variant="outline" size="sm" @click="initialize">刷新分队</Button></div>
          <fieldset :disabled="submitting" class="space-y-5">
            <legend class="sr-only">{{ kindLabel }}投稿表单</legend>
            <div class="form-columns">
              <label class="material-field">素材标题<input v-model="form.title" maxlength="120" required placeholder="用一句话概括这份素材" /><small>{{ form.title.length }} / 120 字</small></label>
              <label class="material-field">所属分队<select v-model="form.team_id" required :disabled="teams.length <= 1"><option value="" disabled>请选择所属分队</option><option v-for="team in teams" :key="team.id" :value="String(team.id)">{{ team.team_name }}</option></select><small>录用后归属于此分队。</small></label>
            </div>
            <div class="form-columns">
              <label class="material-field">时间<input v-model="form.event_time" maxlength="100" required placeholder="例如：2026年9月14日下午" /></label>
              <label class="material-field">地点<input v-model="form.event_location" maxlength="200" required placeholder="填写学校、教室或具体地点" /></label>
            </div>
            <label class="material-field">人物<input v-model="form.event_people" maxlength="300" required placeholder="填写参与人物、身份或群体" /></label>
            <label class="material-field">具体事件<textarea v-model="form.event_description" maxlength="2000" rows="3" required placeholder="说明谁在何时何地做了什么，有什么结果或意义" /><small>{{ form.event_description.length }} / 2000 字</small></label>
            <label class="material-field">正文<textarea v-model="form.content" maxlength="20000" rows="7" required :placeholder="kind === 'MICRO' ? '写下实习故事、感悟或现场见闻...' : '介绍这组照片的故事、拍摄背景与细节...'" /><small>{{ form.content.length }} / 20000 字 · 以纯文本提交</small></label>
            <section class="space-y-3" aria-label="素材图片">
              <div class="flex flex-wrap items-center justify-between gap-3"><h2 class="text-sm font-semibold">图片 {{ kind === 'LIGHT' ? '（必填，1—9 张）' : '（选填，最多 9 张）' }}</h2><label class="upload-button" :class="{ 'opacity-50': uploads.length >= 9 }"><ImagePlus class="h-4 w-4" />添加图片<input type="file" class="sr-only" accept="image/jpeg,image/png,image/gif,image/webp" multiple :disabled="uploads.length >= 9 || submitting" @change="addImages" /></label></div>
              <p class="text-xs text-muted-foreground">支持 JPG、JPEG、PNG、GIF、WEBP，每张不超过 10MB。上传完成后可预览或移除图片。</p>
              <p v-if="uploadError" class="material-error" role="alert">{{ uploadError }}</p>
              <div v-if="uploads.length" class="upload-grid">
                <div v-for="item in uploads" :key="item.id" class="upload-item"><img :src="item.preview" :alt="item.name" /><p class="truncate px-2 pt-2 text-xs" :title="item.name">{{ item.name }}</p><div class="flex flex-wrap items-center justify-between gap-2 p-2 text-xs"><span v-if="item.uploading" class="flex items-center gap-1 text-slate-500" role="status"><Loader2 class="h-3 w-3 animate-spin" />上传中</span><span v-else-if="item.error" class="text-amber-700">上传失败</span><span v-else class="text-emerald-700">已上传</span><div class="flex gap-2"><button v-if="item.error" type="button" class="text-primary hover:underline" :disabled="submitting" @click="uploadImage(item.id)">重试</button><button type="button" class="text-slate-500 hover:underline" :disabled="submitting" :aria-label="`移除图片：${item.name}`" @click="removeImage(item.id)">移除</button></div></div><p v-if="item.error" class="px-2 pb-2 text-xs text-amber-700" role="alert">{{ item.error }}</p></div>
              </div>
            </section>
          </fieldset>
          <p v-if="submitError" class="material-error mt-5" role="alert">{{ submitError }}</p>
          <div class="mt-6 flex flex-wrap items-center gap-4"><Button type="submit" :disabled="submitting || !teams.length || uploadPending || uploadFailed"><Loader2 v-if="submitting" class="mr-2 h-4 w-4 animate-spin" />{{ submitting ? '正在提交...' : '提交给管理员' }}</Button><span class="text-xs text-muted-foreground">{{ uploadPending ? '请等待图片上传完成' : uploadFailed ? '请重试或移除上传失败的图片' : '提交失败时可直接重试，同一份素材不会重复保存。' }}</span></div>
        </form>
      </section>

      <section v-else class="material-panel" aria-label="我的素材记录">
        <form class="material-filters" @submit.prevent="searchMine"><label class="material-field">处理状态<select v-model="statusFilter" @change="searchMine"><option value="all">全部状态</option><option v-for="(label, status) in materialStatusLabels" :key="status" :value="status">{{ label }}</option></select></label><Button type="button" variant="outline" :disabled="historyLoading" @click="loadMine"><RefreshCw class="mr-2 h-4 w-4" />刷新</Button></form>
        <div v-if="historyLoading" class="material-state" role="status"><Loader2 class="h-6 w-6 animate-spin" />正在加载我的记录...</div>
        <div v-else-if="historyError" class="material-state" role="alert"><p>{{ historyError }}</p><Button type="button" variant="outline" @click="loadMine">重新加载</Button></div>
        <div v-else class="material-table-scroll" tabindex="0" role="region" aria-label="我的素材列表，可横向滚动"><table class="material-table"><thead><tr><th scope="col">素材标题</th><th scope="col">所属分队</th><th scope="col">状态</th><th scope="col">提交时间</th><th scope="col">操作</th></tr></thead><tbody><tr v-for="item in history" :key="item.id"><th scope="row" class="max-w-[300px]"><button type="button" class="material-title" @click="openDetail(item.id)">{{ item.title }}</button></th><td>{{ item.team_name }}</td><td><span class="material-status" :class="item.status">{{ materialStatusLabels[item.status] }}</span></td><td>{{ formatDateTime(item.submitted_time) }}</td><td><Button type="button" variant="ghost" size="sm" @click="openDetail(item.id)">查看详情</Button></td></tr><tr v-if="!history.length"><td colspan="5" class="py-12 text-center text-muted-foreground">{{ statusFilter === 'all' ? '尚未提交素材' : '暂无此状态的素材' }}</td></tr></tbody></table></div>
        <nav class="material-pagination" aria-label="我的素材分页"><span>共 {{ historyTotal }} 份素材</span><div class="flex items-center gap-3"><Button type="button" variant="outline" size="sm" :disabled="historyLoading || pageNo <= 1" @click="changePage(pageNo - 1)">上一页</Button><span>{{ pageNo }} / {{ totalPages }}</span><Button type="button" variant="outline" size="sm" :disabled="historyLoading || pageNo >= totalPages" @click="changePage(pageNo + 1)">下一页</Button></div></nav>
      </section>
    </template>
    <Dialog :open="detailOpen" @update:open="setDetailOpen"><DialogScrollContent class="practice-materials w-[calc(100%_-_2rem)] max-w-[880px] gap-0 overflow-hidden rounded-xl p-0"><DialogHeader class="border-b px-6 py-5 pr-12"><DialogTitle>我的素材详情</DialogTitle><DialogDescription>查看已提交的内容与管理员处理结果。</DialogDescription></DialogHeader><div class="material-dialog-body"><div v-if="detailLoading" class="material-state" role="status"><Loader2 class="h-6 w-6 animate-spin" />正在加载...</div><div v-else-if="detailError" class="material-state" role="alert"><p>{{ detailError }}</p><Button type="button" variant="outline" @click="openDetail(detailId!)">重新加载</Button></div><PracticeMaterialContent v-else-if="detail" :material="detail" /></div></DialogScrollContent></Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { CheckCircle2, ImagePlus, Loader2, RefreshCw } from 'lucide-vue-next'
import PageHeader from '@/components/PageHeader.vue'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogHeader, DialogScrollContent, DialogTitle } from '@/components/ui/dialog'
import PracticeMaterialContent from '@/components/materials/PracticeMaterialContent.vue'
import '@/components/materials/materials.css'
import { userAuthApi, type AuthUserInfo } from '@/api/auth'
import type { TeamInfo } from '@/api/adminFoundation'
import { materialKindLabels, materialStatusLabels, materialSubmitRoles, practiceMaterialApi, type PracticeMaterialKind, type PracticeMaterialStatus, type PracticeMaterialInfo, type PracticeMaterialPayload } from '@/api/internshipMaterials'
import { useUserStore } from '@/store/user'
import { formatDateTime } from '@/utils/date'

interface UploadItem { id: number; name: string; file: File; preview: string; url: string; uploading: boolean; error: string }
const route = useRoute()
const userStore = useUserStore()
const kind = computed<PracticeMaterialKind>(() => route.meta.materialKind === 'LIGHT' ? 'LIGHT' : 'MICRO')
const kindLabel = computed(() => materialKindLabels[kind.value])
const canSubmit = computed(() => materialSubmitRoles.includes(userStore.roleCode))
const tab = ref<'submit' | 'mine'>('submit')
const identity = ref<AuthUserInfo | null>(null)
const teams = ref<TeamInfo[]>([])
const initializing = ref(false)
const initError = ref('')
const form = reactive({ title: '', content: '', event_time: '', event_location: '', event_people: '', event_description: '', team_id: '' })
const uploads = ref<UploadItem[]>([])
const uploadError = ref('')
const uploadPending = computed(() => uploads.value.some(item => item.uploading))
const uploadFailed = computed(() => uploads.value.some(item => !item.url && !item.uploading))
const submitting = ref(false)
const submitError = ref('')
const receipt = ref<PracticeMaterialInfo | null>(null)
let submissionKey: string | null = null
let uploadId = 0
let initVersion = 0
let alive = true
watch([() => JSON.stringify(form), () => uploads.value.map(item => item.url).join('\n')], () => { submissionKey = null; submitError.value = '' }, { flush: 'sync' })

async function initialize() {
  const version = ++initVersion
  if (!canSubmit.value) return
  initializing.value = true; initError.value = ''
  try {
    const [user, result] = await Promise.all([userAuthApi.me(), practiceMaterialApi.teams()])
    if (!alive || version !== initVersion) return
    identity.value = user; teams.value = result
    if (!result.some(team => String(team.id) === form.team_id)) form.team_id = String(result.find(team => team.id === user.team_id)?.id || result[0]?.id || '')
  } catch (error) { if (alive && version === initVersion) initError.value = error instanceof Error ? error.message : '账号和分队加载失败，请重试' }
  finally { if (alive && version === initVersion) initializing.value = false }
}

function addImages(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files || [])
  input.value = ''; uploadError.value = ''
  if (submitting.value) return
  for (const file of files) {
    if (uploads.value.length >= 9) { uploadError.value = '每份素材最多上传 9 张图片。'; break }
    if (!['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)) { uploadError.value = '请选择 JPG、JPEG、PNG、GIF 或 WEBP 图片。'; continue }
    if (file.size > 10 * 1024 * 1024) { uploadError.value = '每张图片不能超过 10MB，请压缩后重新选择。'; continue }
    const item: UploadItem = { id: ++uploadId, name: file.name, file, preview: URL.createObjectURL(file), url: '', uploading: false, error: '' }
    uploads.value.push(item)
    void uploadImage(item.id)
  }
}

async function uploadImage(id: number) {
  const item = uploads.value.find(entry => entry.id === id)
  if (!item || item.uploading || item.url || submitting.value) return
  item.uploading = true; item.error = ''
  try {
    const data = new FormData(); data.append('file', item.file)
    const result = await userAuthApi.uploadAttachment(data)
    if (!alive || !uploads.value.includes(item)) return
    if (!result.url) throw new Error('未取得图片地址，请重试')
    item.url = result.url
  } catch (error) { if (alive && uploads.value.includes(item)) item.error = error instanceof Error ? error.message : '图片上传失败，请重试' }
  finally { if (alive && uploads.value.includes(item)) item.uploading = false }
}
function removeImage(id: number) {
  if (submitting.value) return
  const item = uploads.value.find(entry => entry.id === id)
  if (item) URL.revokeObjectURL(item.preview)
  uploads.value = uploads.value.filter(entry => entry.id !== id)
}
function clearImages() { uploads.value.forEach(item => URL.revokeObjectURL(item.preview)); uploads.value = [] }
function newKey() { return typeof crypto.randomUUID === 'function' ? crypto.randomUUID() : Array.from(crypto.getRandomValues(new Uint8Array(16)), byte => byte.toString(16).padStart(2, '0')).join('') }

async function submitMaterial() {
  if (submitting.value || initializing.value || !canSubmit.value || uploadPending.value || uploadFailed.value) return
  const fields = { title: form.title.trim(), content: form.content.trim(), event_time: form.event_time.trim(), event_location: form.event_location.trim(), event_people: form.event_people.trim(), event_description: form.event_description.trim() }
  if (Object.values(fields).some(value => !value)) { submitError.value = '请填写标题、正文以及时间、地点、人物、具体事件。'; return }
  if (fields.title.length > 120 || fields.content.length > 20000 || fields.event_time.length > 100 || fields.event_location.length > 200 || fields.event_people.length > 300 || fields.event_description.length > 2000) { submitError.value = '填写内容超出字数限制，请缩短后提交。'; return }
  if (!teams.value.some(team => String(team.id) === form.team_id)) { submitError.value = '请选择可投稿的分队。'; return }
  const urls = uploads.value.map(item => item.url)
  if (urls.length > 9 || (kind.value === 'LIGHT' && !urls.length)) { submitError.value = '光影实习需至少 1 张图片，每份素材最多 9 张。'; return }
  submitting.value = true; submitError.value = ''
  try {
    submissionKey ||= newKey()
    const payload: PracticeMaterialPayload = { ...fields, kind: kind.value, team_id: Number(form.team_id), image_urls: urls, submission_key: submissionKey }
    const result = await practiceMaterialApi.submit(payload)
    if (!alive) return
    receipt.value = result
  } catch (error) { if (alive) submitError.value = error instanceof Error ? error.message : '提交失败，请重试' }
  finally { if (alive) submitting.value = false }
}
function startAnother() {
  receipt.value = null
  Object.assign(form, { title: '', content: '', event_time: '', event_location: '', event_people: '', event_description: '' })
  clearImages(); submissionKey = null; submitError.value = ''; uploadError.value = ''
}

const history = ref<PracticeMaterialInfo[]>([])
const historyLoading = ref(false)
const historyError = ref('')
const historyTotal = ref(0)
const statusFilter = ref<PracticeMaterialStatus | 'all'>('all')
const pageNo = ref(1)
const pageSize = 10
const totalPages = computed(() => Math.max(1, Math.ceil(historyTotal.value / pageSize)))
let historyVersion = 0
async function loadMine() {
  if (!canSubmit.value) return
  const version = ++historyVersion
  historyLoading.value = true; historyError.value = ''
  try {
    const result = await practiceMaterialApi.mine({ kind: kind.value, status: statusFilter.value === 'all' ? undefined : statusFilter.value, page_no: pageNo.value, page_size: pageSize })
    if (!alive || version !== historyVersion) return
    historyTotal.value = result.total
    if (pageNo.value > totalPages.value) { pageNo.value = totalPages.value; await loadMine(); return }
    history.value = result.items
  } catch (error) { if (alive && version === historyVersion) historyError.value = error instanceof Error ? error.message : '投稿记录加载失败，请重试' }
  finally { if (alive && version === historyVersion) historyLoading.value = false }
}
function showMine() { if (submitting.value) return; tab.value = 'mine'; pageNo.value = 1; void loadMine() }
function searchMine() { pageNo.value = 1; void loadMine() }
function changePage(page: number) { pageNo.value = page; void loadMine() }
const detailOpen = ref(false)
const detailId = ref<number | null>(null)
const detail = ref<PracticeMaterialInfo | null>(null)
const detailLoading = ref(false)
const detailError = ref('')
let detailVersion = 0
function setDetailOpen(value: boolean) { detailOpen.value = value; if (!value) { detailVersion++; detail.value = null } }
async function openDetail(id: number) {
  const version = ++detailVersion
  detailId.value = id; detailOpen.value = true; detail.value = null; detailLoading.value = true; detailError.value = ''
  try { const result = await practiceMaterialApi.getMine(id); if (alive && version === detailVersion && detailOpen.value) detail.value = result }
  catch (error) { if (alive && version === detailVersion) detailError.value = error instanceof Error ? error.message : '素材详情加载失败，请重试' }
  finally { if (alive && version === detailVersion) detailLoading.value = false }
}
onMounted(initialize)
onBeforeUnmount(() => { alive = false; initVersion++; historyVersion++; detailVersion++; clearImages() })
</script>

<style scoped>
.form-columns { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; }
.upload-button { position: relative; display: inline-flex; align-items: center; gap: 8px; cursor: pointer; border: 1px solid #cbd5e1; border-radius: 7px; padding: 8px 12px; font-size: 13px; }
.upload-button:focus-within { outline: 2px solid var(--primary-color); outline-offset: 2px; }
.upload-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; }
.upload-item { overflow: hidden; border: 1px solid #e2e8f0; border-radius: 10px; }
.upload-item img { width: 100%; aspect-ratio: 4 / 3; object-fit: cover; }
@media (max-width: 700px) { .form-columns { grid-template-columns: 1fr; }.upload-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
