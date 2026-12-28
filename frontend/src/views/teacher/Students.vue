<template>
  <div class="students-page">
    <PageHeader title="学生管理" subtitle="维护我负责分队的学生个人宣传账号。每名学生使用自己的账号登录并提交稿件。">
      <template #actions><Button type="button" :disabled="!canCreate" @click="openCreate"><Plus class="mr-2 h-4 w-4" aria-hidden="true" />新增学生账号</Button></template>
    </PageHeader>

    <div v-if="!canManage" class="state-panel" role="alert">仅驻县教师可以使用学生管理。</div>
    <template v-else>
      <section class="scope-note" aria-label="管理范围">
        <UsersRound class="h-5 w-5 shrink-0 text-primary" aria-hidden="true" />
        <div><strong>每名学生一个独立宣传账号</strong><p>建议使用学号作为账号。你可管理本人所属分队和担任驻县教师分队的学生，不修改教师角色或审核权限。</p></div>
      </section>
      <div v-if="teamsLoading" class="inline-state" role="status"><Loader2 class="h-4 w-4 animate-spin" aria-hidden="true" />正在加载管理分队...</div>
      <div v-else-if="teamsError" class="error-banner" role="alert"><span>{{ teamsError }}</span><Button type="button" variant="outline" size="sm" @click="reloadAll">重新加载分队</Button></div>
      <div v-else-if="!teams.length" class="notice" role="status">当前没有可管理的启用分队，请联系管理员设置所属分队或驻县教师。分队配置完成后可刷新页面。</div>
      <div v-if="scopeNotice" class="notice" role="status">{{ scopeNotice }}</div>

      <section class="student-panel" aria-label="学生账号列表">
        <form class="filters" @submit.prevent="searchStudents">
          <label class="search-field"><span class="sr-only">搜索学生姓名、账号或手机号</span><Search class="h-4 w-4" aria-hidden="true" /><input v-model="keyword" type="search" maxlength="120" placeholder="搜索学生姓名、账号或手机号" /></label>
          <label class="filter-field"><span>分队</span><select v-model="teamFilter" :disabled="teamsLoading || Boolean(teamsError)" @change="searchStudents"><option value="all">全部管理分队</option><option v-for="team in teams" :key="team.id" :value="String(team.id)">{{ team.team_name }}</option></select></label>
          <label class="filter-field"><span>状态</span><select v-model="statusFilter" @change="searchStudents"><option value="all">全部状态</option><option value="1">已启用</option><option value="0">已禁用</option></select></label>
          <Button type="submit" variant="outline">搜索</Button>
          <Button type="button" variant="ghost" @click="resetFilters">重置</Button>
          <Button type="button" variant="outline" :disabled="loading || teamsLoading" @click="reloadAll"><RefreshCw class="mr-2 h-4 w-4" aria-hidden="true" />刷新</Button>
        </form>
        <div class="list-summary"><span>管理分队 {{ teams.length }} 个</span><span>当前筛选 {{ total }} 名学生</span></div>
        <div v-if="actionError" class="error-banner" role="alert">{{ actionError }}</div>
        <div v-if="loading" class="state-panel" role="status"><Loader2 class="h-6 w-6 animate-spin" aria-hidden="true" />正在加载学生账号...</div>
        <div v-else-if="listError" class="state-panel" role="alert"><p>{{ listError }}</p><Button type="button" variant="outline" @click="loadStudents">重新加载</Button></div>
        <div v-else class="table-scroll" role="region" aria-label="学生账号表，可横向滚动" tabindex="0">
          <table class="student-table">
            <caption class="sr-only">当前教师管理范围内的学生个人宣传账号</caption>
            <thead><tr><th scope="col">学生姓名 / 账号</th><th scope="col">所属分队</th><th scope="col">手机号</th><th scope="col">状态</th><th scope="col">最近登录</th><th scope="col">操作</th></tr></thead>
            <tbody>
              <tr v-for="student in students" :key="student.id">
                <th scope="row"><strong>{{ student.nickname || student.username }}</strong><span class="account-name">{{ student.username }}</span></th>
                <td>{{ student.team_name || '-' }}</td><td>{{ student.phone || '-' }}</td>
                <td><span class="status-chip" :class="student.status === 1 ? 'enabled' : 'disabled'">{{ student.status === 1 ? '已启用' : '已禁用' }}</span></td><td>{{ formatDateTime(student.last_login_time) }}</td>
                <td><div class="row-actions">
                  <Button type="button" variant="ghost" size="sm" @click="openExisting(student.id, 'view')">详情</Button>
                  <Button type="button" variant="outline" size="sm" :disabled="isBusy(student.id) || !canCreate" @click="openExisting(student.id, 'edit')">编辑</Button>
                  <Button type="button" variant="outline" size="sm" :disabled="isBusy(student.id)" @click="changeStatus(student, student.status === 1 ? 0 : 1)"><Loader2 v-if="isBusy(student.id)" class="mr-1 h-3 w-3 animate-spin" aria-hidden="true" />{{ student.status === 1 ? '禁用' : '启用' }}</Button>
                  <Button type="button" variant="ghost" size="sm" :disabled="isBusy(student.id)" @click="openPasswordReset(student)">重置密码</Button>
                </div></td>
              </tr>
              <tr v-if="!students.length"><td colspan="6" class="empty-cell">{{ teams.length ? '暂无符合条件的学生账号' : '暂无可管理的学生账号' }}</td></tr>
            </tbody>
          </table>
        </div>
        <nav class="pagination" aria-label="学生列表分页">
          <label class="filter-field"><span>每页</span><select v-model="pageSize" @change="searchStudents"><option :value="10">10 条</option><option :value="20">20 条</option><option :value="50">50 条</option></select></label>
          <div class="page-buttons"><Button type="button" variant="outline" size="sm" :disabled="loading || pageNo <= 1" @click="changePage(pageNo - 1)">上一页</Button><span>第 {{ pageNo }} / {{ totalPages }} 页</span><Button type="button" variant="outline" size="sm" :disabled="loading || pageNo >= totalPages" @click="changePage(pageNo + 1)">下一页</Button></div>
        </nav>
      </section>
    </template>

    <Dialog :open="editorOpen" @update:open="setEditorOpen">
      <DialogScrollContent class="w-[calc(100%_-_2rem)] max-w-[600px] gap-0 overflow-hidden rounded-xl p-0" @escape-key-down="preventEditorClose" @interact-outside="preventEditorClose">
        <DialogHeader class="border-b px-6 py-5 pr-12"><DialogTitle>{{ dialogMode === 'view' ? '学生账号详情' : dialogMode === 'edit' ? '编辑学生账号' : '新增学生账号' }}</DialogTitle><DialogDescription>学生通过个人账号登录宣传平台。所属分队仅可选择当前教师的管理分队。</DialogDescription></DialogHeader>
        <div class="dialog-body">
          <div v-if="detailLoading" class="state-panel" role="status"><Loader2 class="h-5 w-5 animate-spin" aria-hidden="true" />正在加载学生信息...</div>
          <div v-else-if="detailError" class="state-panel" role="alert"><p>{{ detailError }}</p><Button v-if="editingId" type="button" variant="outline" @click="loadStudentDetail(editingId)">重新加载</Button></div>
          <form v-else class="account-form" @submit.prevent="saveStudent">
            <fieldset :disabled="saving || dialogMode === 'view'" class="account-form">
              <legend class="sr-only">学生个人宣传账号信息</legend>
              <label class="field">宣传账号<span class="required-label">必填</span><input v-model="form.username" :readonly="dialogMode !== 'create'" maxlength="50" required autocomplete="off" placeholder="建议填写学号，账号不可重复" /><small>每名学生使用独立账号，创建后账号不再修改。</small></label>
              <label v-if="dialogMode === 'create'" class="field">初始密码<span class="required-label">必填</span><input v-model="form.password" type="password" required minlength="6" maxlength="72" autocomplete="new-password" placeholder="至少 6 个字符" /><small>至少 6 个字符，最多 72 字节（中文等字符占多个字节）。</small></label>
              <label class="field">学生姓名<span class="required-label">必填</span><input v-model="form.nickname" maxlength="50" required placeholder="请输入学生真实姓名" /></label>
              <label class="field">手机号<input v-model="form.phone" type="tel" maxlength="20" placeholder="选填" /></label>
              <label class="field">所属分队<span class="required-label">必填</span><select v-model="form.team_id" required><option value="" disabled>请选择管理分队</option><option v-if="selectedStudent?.team_id && !teams.some(team => team.id === selectedStudent?.team_id)" :value="String(selectedStudent.team_id)">{{ selectedStudent.team_name || '原所属分队（当前不可管理）' }}</option><option v-for="team in teams" :key="team.id" :value="String(team.id)">{{ team.team_name }}</option></select></label>
              <label class="field">账号状态<select v-model="form.status"><option value="1">已启用</option><option value="0">已禁用</option></select></label>
            </fieldset>
            <p v-if="dialogMode === 'view' && selectedStudent" class="form-note">账号角色：{{ selectedStudent.role_name || '学生' }} · 最近登录：{{ formatDateTime(selectedStudent.last_login_time) }}</p>
            <p v-if="saveError" class="error-text" role="alert">{{ saveError }}</p>
            <div class="dialog-actions"><Button type="button" variant="outline" :disabled="saving" @click="setEditorOpen(false)">{{ dialogMode === 'view' ? '关闭' : '取消' }}</Button><Button v-if="dialogMode !== 'view'" type="submit" :disabled="saving || !canCreate"><Loader2 v-if="saving" class="mr-2 h-4 w-4 animate-spin" aria-hidden="true" />{{ saving ? '正在保存...' : '保存账号' }}</Button></div>
          </form>
        </div>
      </DialogScrollContent>
    </Dialog>

    <Dialog :open="passwordOpen" @update:open="setPasswordOpen">
      <DialogScrollContent class="w-[calc(100%_-_2rem)] max-w-[480px] gap-0 overflow-hidden rounded-xl p-0" @escape-key-down="preventPasswordClose" @interact-outside="preventPasswordClose">
        <DialogHeader class="border-b px-6 py-5 pr-12"><DialogTitle>重置学生密码</DialogTitle><DialogDescription>{{ passwordStudent?.nickname || passwordStudent?.username }}（{{ passwordStudent?.username }}）重置后需使用新密码登录。</DialogDescription></DialogHeader>
        <form class="account-form dialog-body" @submit.prevent="savePassword">
          <fieldset :disabled="passwordSaving" class="account-form"><legend class="sr-only">设置新密码</legend><label class="field">新密码<input v-model="newPassword" type="password" required minlength="6" maxlength="72" autocomplete="new-password" /><small>至少 6 个字符，最多 72 字节（中文等字符占多个字节）。</small></label><label class="field">确认新密码<input v-model="confirmPassword" type="password" required minlength="6" maxlength="72" autocomplete="new-password" /></label></fieldset>
          <p v-if="passwordError" class="error-text" role="alert">{{ passwordError }}</p>
          <div class="dialog-actions"><Button type="button" variant="outline" :disabled="passwordSaving" @click="setPasswordOpen(false)">取消</Button><Button type="submit" :disabled="passwordSaving"><Loader2 v-if="passwordSaving" class="mr-2 h-4 w-4 animate-spin" aria-hidden="true" />{{ passwordSaving ? '正在重置...' : '确认重置' }}</Button></div>
        </form>
      </DialogScrollContent>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { isAxiosError } from 'axios'
import { useRoute } from 'vue-router'
import { Loader2, Plus, RefreshCw, Search, UsersRound } from 'lucide-vue-next'
import PageHeader from '@/components/PageHeader.vue'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogHeader, DialogScrollContent, DialogTitle } from '@/components/ui/dialog'
import { teacherStudentApi, type TeacherStudentRequest } from '@/api/teacherStudents'
import type { TeamInfo, UserInfo } from '@/api/adminFoundation'
import { useUserStore } from '@/store/user'
import { passwordValidationError } from '@/utils/password'
import { formatDateTime } from '@/utils/date'
import { confirm } from '@/lib/confirm'
import { toast } from '@/lib/toast'

type DialogMode = 'create' | 'edit' | 'view'
const route = useRoute()
const userStore = useUserStore()
const canManage = computed(() => ['TEACHER', 'INSTRUCTOR'].includes(userStore.roleCode))
const teams = ref<TeamInfo[]>([])
const teamsLoading = ref(false)
const teamsLoaded = ref(false)
const teamsError = ref('')
const scopeNotice = ref('')
const students = ref<UserInfo[]>([])
const keyword = ref('')
const teamFilter = ref('all')
const statusFilter = ref('all')
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)
const loading = ref(false)
const listError = ref('')
const actionError = ref('')
const busyIds = ref<number[]>([])
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
const canCreate = computed(() => canManage.value && teamsLoaded.value && !teamsLoading.value && !teamsError.value && teams.value.length > 0)
const editorOpen = ref(false)
const dialogMode = ref<DialogMode>('create')
const editingId = ref<number | null>(null)
const selectedStudent = ref<UserInfo | null>(null)
const detailLoading = ref(false)
const detailError = ref('')
const saving = ref(false)
const saveError = ref('')
const emptyForm = () => ({ username: '', password: '', nickname: '', phone: '', team_id: '', status: '1' })
const form = ref(emptyForm())
const passwordOpen = ref(false)
const passwordStudent = ref<UserInfo | null>(null)
const newPassword = ref('')
const confirmPassword = ref('')
const passwordSaving = ref(false)
const passwordError = ref('')
let teamsVersion = 0
let listVersion = 0
let detailVersion = 0
let active = true
let initialScopeApplied = false
const studentRoles = ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN']
const errorMessage = (error: unknown, fallback: string) => {
  if (isAxiosError<{ message?: string }>(error)) {
    const message = error.response?.data?.message
    return typeof message === 'string' && message.trim() ? message.trim() : fallback
  }
  return error instanceof Error ? error.message : fallback
}

async function loadTeams() {
  if (!canManage.value) return
  const version = ++teamsVersion
  teamsLoading.value = true
  teamsError.value = ''
  try {
    const result = await teacherStudentApi.teams()
    if (!active || version !== teamsVersion) return
    teams.value = result || []
    teamsLoaded.value = true
    if (!initialScopeApplied) {
      initialScopeApplied = true
      const requestedId = Number(route.query.team_id)
      if (Number.isSafeInteger(requestedId) && requestedId > 0) {
        if (teams.value.some(team => team.id === requestedId)) teamFilter.value = String(requestedId)
        else scopeNotice.value = '该分队不在当前管理范围内，已显示全部可管理分队。'
      }
    }
    if (teamFilter.value !== 'all' && !teams.value.some(team => String(team.id) === teamFilter.value)) teamFilter.value = 'all'
  } catch (error) {
    if (active && version === teamsVersion) teamsError.value = errorMessage(error, '管理分队加载失败，请重试。')
  } finally {
    if (active && version === teamsVersion) teamsLoading.value = false
  }
}

async function loadStudents() {
  if (!canManage.value) return
  const version = ++listVersion
  loading.value = true
  listError.value = ''
  try {
    const result = await teacherStudentApi.list({
      page_no: pageNo.value, page_size: pageSize.value,
      keyword: keyword.value.trim() || undefined,
      team_id: teamFilter.value === 'all' ? undefined : Number(teamFilter.value),
      status: statusFilter.value === 'all' ? undefined : Number(statusFilter.value) as 0 | 1,
    })
    if (!active || version !== listVersion) return
    total.value = result.total || 0
    if (pageNo.value > totalPages.value) {
      pageNo.value = totalPages.value
      await loadStudents()
      return
    }
    students.value = result.items || []
    pageNo.value = result.page_no || pageNo.value
  } catch (error) {
    if (!active || version !== listVersion) return
    students.value = []
    total.value = 0
    listError.value = errorMessage(error, '学生账号加载失败，请重试。')
  } finally {
    if (active && version === listVersion) loading.value = false
  }
}

async function reloadAll() { await loadTeams(); if (active) await loadStudents() }
function searchStudents() { pageNo.value = 1; void loadStudents() }
function resetFilters() { keyword.value = ''; teamFilter.value = 'all'; statusFilter.value = 'all'; scopeNotice.value = ''; searchStudents() }
function changePage(page: number) { if (page < 1 || page > totalPages.value || loading.value) return; pageNo.value = page; void loadStudents() }
function isBusy(id: number) { return busyIds.value.includes(id) }

function setEditorOpen(open: boolean) {
  if (!open && saving.value) return
  editorOpen.value = open
  if (!open) { detailVersion += 1; form.value.password = ''; saveError.value = '' }
}
function preventEditorClose(event: Event) { if (saving.value) event.preventDefault() }
function openCreate() {
  if (!canCreate.value || saving.value) return
  detailVersion += 1
  editingId.value = null
  selectedStudent.value = null
  dialogMode.value = 'create'
  detailError.value = ''; saveError.value = ''; detailLoading.value = false
  form.value = emptyForm()
  form.value.team_id = teamFilter.value !== 'all' ? teamFilter.value : teams.value.length === 1 ? String(teams.value[0]!.id) : ''
  editorOpen.value = true
}
async function openExisting(id: number, mode: 'edit' | 'view') {
  if (!canManage.value || saving.value) return
  editingId.value = id
  dialogMode.value = mode
  saveError.value = ''
  editorOpen.value = true
  await loadStudentDetail(id)
}
async function loadStudentDetail(id: number) {
  const version = ++detailVersion
  selectedStudent.value = null
  detailLoading.value = true
  detailError.value = ''
  try {
    const student = await teacherStudentApi.get(id)
    if (!active || version !== detailVersion || !editorOpen.value) return
    if (!student || !studentRoles.includes(student.role_code || '')) throw new Error('该账号不是可管理的学生账号。')
    selectedStudent.value = student
    form.value = { username: student.username, password: '', nickname: student.nickname || '', phone: student.phone || '', team_id: student.team_id ? String(student.team_id) : '', status: String(student.status) }
  } catch (error) {
    if (active && version === detailVersion) detailError.value = errorMessage(error, '学生信息加载失败，请重试。')
  } finally {
    if (active && version === detailVersion) detailLoading.value = false
  }
}
async function saveStudent() {
  if (saving.value || dialogMode.value === 'view' || detailLoading.value || detailError.value || !canCreate.value) return
  const teamId = Number(form.value.team_id)
  if (!form.value.username.trim() || !form.value.nickname.trim()) { saveError.value = '请填写学生账号和姓名。'; return }
  if (form.value.username.trim().length > 50 || form.value.nickname.trim().length > 50) { saveError.value = '账号和姓名不能超过 50 个字符。'; return }
  if (form.value.phone.trim().length > 20) { saveError.value = '手机号不能超过 20 个字符。'; return }
  if (!teams.value.some(team => team.id === teamId)) { saveError.value = '请选择当前管理范围内的分队。'; return }
  if (dialogMode.value === 'create') {
    const passwordErrorMessage = passwordValidationError(form.value.password.trim())
    if (passwordErrorMessage) { saveError.value = passwordErrorMessage; return }
  }
  const payload: TeacherStudentRequest = { username: form.value.username.trim(), nickname: form.value.nickname.trim(), phone: form.value.phone.trim() || null, team_id: teamId, status: Number(form.value.status) as 0 | 1 }
  saving.value = true
  saveError.value = ''
  try {
    if (editingId.value) await teacherStudentApi.update(editingId.value, payload)
    else await teacherStudentApi.create({ ...payload, password: form.value.password.trim() })
    if (!active) return
    editorOpen.value = false
    form.value.password = ''
    detailVersion += 1
    toast.success(editingId.value ? '学生账号已更新' : '学生个人宣传账号已创建')
    await loadStudents()
  } catch (error) {
    if (active) saveError.value = errorMessage(error, '保存失败，请重试。')
  } finally { if (active) saving.value = false }
}
async function changeStatus(student: UserInfo, status: 0 | 1) {
  if (!canManage.value || isBusy(student.id)) return
  busyIds.value = [...busyIds.value, student.id]
  actionError.value = ''
  try {
    try { await confirm(`确认${status === 1 ? '启用' : '禁用'}学生“${student.nickname || student.username}”的账号吗？`, '修改学生账号状态') } catch { return }
    if (!active) return
    await teacherStudentApi.setStatus(student.id, status)
    if (!active) return
    toast.success(status === 1 ? '学生账号已启用' : '学生账号已禁用')
    await loadStudents()
  } catch (error) { if (active) actionError.value = errorMessage(error, '状态修改失败，请重试。') }
  finally { if (active) busyIds.value = busyIds.value.filter(id => id !== student.id) }
}
function setPasswordOpen(open: boolean) {
  if (!open && passwordSaving.value) return
  passwordOpen.value = open
  if (!open) { newPassword.value = ''; confirmPassword.value = ''; passwordError.value = '' }
}
function preventPasswordClose(event: Event) { if (passwordSaving.value) event.preventDefault() }
function openPasswordReset(student: UserInfo) {
  if (!canManage.value || passwordSaving.value || isBusy(student.id)) return
  passwordStudent.value = student
  newPassword.value = ''; confirmPassword.value = ''; passwordError.value = ''
  passwordOpen.value = true
}
async function savePassword() {
  if (passwordSaving.value || !passwordStudent.value || !canManage.value) return
  const password = newPassword.value.trim()
  const validationError = passwordValidationError(password)
  if (validationError) { passwordError.value = validationError; return }
  if (password !== confirmPassword.value.trim()) { passwordError.value = '两次输入的密码不一致。'; return }
  passwordSaving.value = true
  passwordError.value = ''
  try {
    await teacherStudentApi.resetPassword(passwordStudent.value.id, password)
    if (!active) return
    passwordOpen.value = false
    newPassword.value = ''; confirmPassword.value = ''
    toast.success('密码已重置，请将新密码告知该学生')
  } catch (error) { if (active) passwordError.value = errorMessage(error, '密码重置失败，请重试。') }
  finally { if (active) passwordSaving.value = false }
}
onMounted(() => { void reloadAll() })
onBeforeUnmount(() => { active = false; teamsVersion += 1; listVersion += 1; detailVersion += 1; form.value.password = ''; newPassword.value = ''; confirmPassword.value = '' })
</script>

<style scoped lang="scss">
.students-page { min-width: 0; color: #1f2937; }
.scope-note { display: flex; align-items: flex-start; gap: 12px; padding: 18px 20px; margin: 16px 0; border: 1px solid #dceee3; border-radius: 12px; background: #f5fcf8; }
.scope-note strong { font-size: 15px; }.scope-note p { margin-top: 6px; font-size: 13px; line-height: 1.7; color: #64748b; }
.student-panel { padding: 20px; margin-top: 18px; border: 1px solid #e5e7eb; border-radius: 12px; background: #fff; }
.filters { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }.filter-field { display: flex; align-items: center; gap: 8px; font-size: 13px; color: #64748b; }
.filter-field select, .field input, .field select { min-height: 38px; padding: 8px 10px; border: 1px solid #d1d5db; border-radius: 7px; background: #fff; color: #1f2937; font-size: 14px; }
.filter-field select { max-width: 220px; }.search-field { display: flex; align-items: center; gap: 8px; min-width: 240px; padding: 8px 12px; border: 1px solid #d1d5db; border-radius: 7px; color: #94a3b8; }.search-field input { width: 260px; max-width: 100%; outline: none; font-size: 14px; color: #1f2937; }
.search-field:focus-within, input:focus-visible, select:focus-visible, .table-scroll:focus-visible { outline: 2px solid var(--primary-color); outline-offset: 2px; }
.list-summary { display: flex; gap: 20px; padding: 18px 0 12px; font-size: 13px; color: #64748b; }.table-scroll { max-width: 100%; overflow: auto; border: 1px solid #edf0f4; border-radius: 8px; }
.student-table { width: 100%; min-width: 950px; border-collapse: collapse; font-size: 13px; }.student-table th, .student-table td { padding: 14px; border-bottom: 1px solid #edf0f4; text-align: left; }.student-table thead { background: #f8fafc; color: #64748b; }.student-table tbody tr:hover { background: #fafcfb; }.student-table tbody th { min-width: 170px; font-weight: 400; }.account-name { display: block; margin-top: 5px; color: #64748b; font-size: 12px; }.row-actions { display: flex; gap: 6px; white-space: nowrap; }.status-chip { display: inline-block; padding: 3px 9px; border-radius: 20px; white-space: nowrap; font-size: 12px; }.status-chip.enabled { background: #ecfdf5; color: #047857; }.status-chip.disabled { background: #f1f5f9; color: #64748b; }
.pagination { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 14px; margin-top: 18px; }.page-buttons { display: flex; align-items: center; gap: 12px; font-size: 13px; color: #64748b; }
.state-panel { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 14px; min-height: 180px; color: #64748b; text-align: center; }.empty-cell { padding: 48px !important; text-align: center !important; color: #64748b; }.inline-state { display: flex; align-items: center; gap: 8px; font-size: 13px; color: #64748b; }
.notice, .error-banner { padding: 12px 16px; margin: 12px 0; border-radius: 8px; font-size: 13px; line-height: 1.7; }.notice { background: #fff7ed; color: #9a3412; }.error-banner { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; background: #fef2f2; color: #b91c1c; }
.dialog-body { max-height: 72vh; overflow-y: auto; padding: 22px 24px; }.account-form { display: grid; gap: 17px; }.field { display: flex; flex-wrap: wrap; align-items: center; gap: 7px; font-size: 14px; color: #374151; }.field input, .field select { width: 100%; }.field input[readonly], .field input:disabled, .field select:disabled { background: #f8fafc; color: #64748b; }.field small, .form-note { color: #64748b; font-size: 12px; line-height: 1.6; }.required-label { color: #94a3b8; font-size: 12px; }.dialog-actions { display: flex; justify-content: flex-end; gap: 12px; padding-top: 8px; }.error-text { color: #b91c1c; font-size: 13px; line-height: 1.6; }
@media (max-width: 640px) { .students-page :deep(.page-header) { align-items: flex-start; gap: 12px; flex-direction: column; }.student-panel { padding: 14px; }.search-field { width: 100%; min-width: 0; }.search-field input { width: 100%; }.dialog-body { padding: 18px; }.scope-note { padding: 14px; } }
</style>
