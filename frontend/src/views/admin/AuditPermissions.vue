<template>
  <div class="space-y-6 p-6">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold">审核权限配置</h1>
        <p class="mt-2 text-sm text-muted-foreground">学生通过个人账号提交稿件，系统完成 AI 初审后进入人工审核。</p>
      </div>
      <Button :disabled="optionsLoading || !!optionsError" @click="showModal = true">新增分配</Button>
    </div>

    <div v-if="optionsError" role="alert" class="flex items-center gap-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
      <span>{{ optionsError }}</span>
      <Button variant="outline" :disabled="optionsLoading" @click="loadOptions">重试加载选项</Button>
    </div>

    <section class="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm" aria-label="学生提交与 AI 初审">
      <div class="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 bg-slate-50 px-6 py-4">
        <h2 class="text-xl font-bold">L0：学生个人提交 / AI 初审</h2>
        <span class="rounded-full bg-emerald-50 px-3 py-1 text-sm text-emerald-700">提交后自动启动</span>
      </div>
      <ol class="grid gap-4 p-6 md:grid-cols-3">
        <li class="rounded-lg bg-slate-50 p-4"><h3 class="font-semibold">1. 学生个人账号投稿</h3><p class="mt-2 text-sm leading-6 text-muted-foreground">每位学生使用自己的账号填写并提交稿件，系统记录作者和所属分队。</p></li>
        <li class="rounded-lg bg-slate-50 p-4"><h3 class="font-semibold">2. 自动进行 AI 初审</h3><p class="mt-2 text-sm leading-6 text-muted-foreground">提交即进入 AI 检测。学生可在“我的投稿”查看进度和修改建议，无需单独发起检测。</p></li>
        <li class="rounded-lg bg-slate-50 p-4"><h3 class="font-semibold">3. 通过后进入 L1 审核</h3><p class="mt-2 text-sm leading-6 text-muted-foreground">AI 通过后流转至分队宣传员；未通过时由学生根据审核意见修改后重新提交。</p></li>
      </ol>
      <p class="px-6 pb-5 text-sm text-muted-foreground">L0 由系统自动执行，无需分配审核人。下方配置 L1—L5 人工审核权限。</p>
    </section>

    <div
      v-for="level in auditLevels"
      :key="level.value"
      :class="['overflow-hidden rounded-xl border shadow-sm', getLevelTheme(level.value).container]"
    >
      <div :class="['border-b px-6 py-4', getLevelTheme(level.value).header]">
        <h2 class="text-xl font-bold">{{ level.label }}</h2>
      </div>
      <div class="bg-white/80 p-4">
        <template v-if="getLevelItems(level.value).length">
          <table class="w-full table-fixed border-collapse text-left">
            <thead>
              <tr class="border-b">
                <th class="w-5/12 p-4">用户</th>
                <th class="w-5/12 p-4">目标分队</th>
                <th class="w-2/12 p-4">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in getLevelItems(level.value)" :key="item.id" class="border-b">
                <td class="p-4">
                  <div class="flex items-center">
                    <Avatar class="mr-3 h-8 w-8">
                      <AvatarImage :src="getUserAvatar(item.user_id)" />
                      <AvatarFallback>{{ getUserName(item.user_id).charAt(0) }}</AvatarFallback>
                    </Avatar>
                    <span>{{ getUserName(item.user_id) }} (ID: {{ item.user_id }})</span>
                  </div>
                </td>
                <td class="p-4">{{ item.target_team_id ? getTeamName(item.target_team_id) : '全局' }}</td>
                <td class="p-4">
                  <button class="text-red-500 hover:text-red-700" @click="handleDelete(item.id!)">移除</button>
                </td>
              </tr>
            </tbody>
          </table>

          <div class="mt-4 flex items-center justify-between">
            <div class="min-w-[120px] text-sm text-muted-foreground">共 {{ getLevelTotal(level.value) }} 条</div>
            <div class="flex flex-1 items-center justify-center gap-2">
              <Button
                variant="outline"
                size="icon-sm"
                class="h-8 w-8"
                :disabled="pageStates[level.value].pageNo <= 1"
                @click="changePage(level.value, pageStates[level.value].pageNo - 1)"
              >
                <ChevronLeft class="h-4 w-4" />
              </Button>
              <span class="whitespace-nowrap text-sm text-muted-foreground">第</span>
              <Input
                v-model="pageStates[level.value].jumpPage"
                class="h-8 w-14 px-1 text-center"
                @keyup.enter="handleJumpPage(level.value)"
                @blur="handleJumpPage(level.value)"
              />
              <span class="whitespace-nowrap text-sm text-muted-foreground">
                页 / 共 {{ getTotalPages(level.value) }} 页
              </span>
              <Button
                variant="outline"
                size="icon-sm"
                class="h-8 w-8"
                :disabled="pageStates[level.value].pageNo >= getTotalPages(level.value)"
                @click="changePage(level.value, pageStates[level.value].pageNo + 1)"
              >
                <ChevronRight class="h-4 w-4" />
              </Button>
            </div>
            <div class="flex min-w-[140px] items-center justify-end gap-2">
              <span class="text-sm text-muted-foreground">每页</span>
              <Select :model-value="String(pageStates[level.value].pageSize)" @update:model-value="onPageSizeChange(level.value, $event)">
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
        <div v-else class="rounded border border-dashed border-gray-200 bg-gray-50 px-4 py-4 text-gray-500">暂无数据</div>
      </div>
    </div>

    <div v-if="showModal" class="fixed inset-0 flex items-center justify-center bg-black/50">
      <div class="w-96 space-y-4 rounded bg-white p-6">
        <h2 class="text-xl font-bold">新增权限分配</h2>
        <div>
          <label class="block text-sm">用户</label>
          <select v-model="form.user_id" class="w-full rounded border p-2">
            <option disabled :value="0">请选择用户</option>
            <option v-for="user in users" :key="user.id" :value="user.id">
              {{ user.nickname || user.username }}
            </option>
          </select>
        </div>
        <div>
          <label class="block text-sm">审核层级</label>
          <select v-model="form.audit_level" class="w-full rounded border p-2">
            <option v-for="level in auditLevels" :key="level.value" :value="level.value">
              {{ level.label }}
            </option>
          </select>
        </div>
        <div v-if="form.audit_level === 1 || form.audit_level === 2">
          <label class="block text-sm">目标分队</label>
          <select v-model="form.target_team_id" class="w-full rounded border p-2">
            <option :value="null">请选择分队</option>
            <option v-for="team in teams" :key="team.id" :value="team.id">
              {{ team.team_name }}
            </option>
          </select>
        </div>
        <div class="flex justify-end gap-2">
          <Button variant="outline" @click="showModal = false">取消</Button>
          <Button :disabled="saving" @click="handleSubmit">{{ saving ? '保存中...' : '保存' }}</Button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { addAuditPermission, deleteAuditPermission, pageAuditPermissions, type AuditPermission } from '@/api/auditPermission'
import { adminFoundationApi, type TeamInfo, type UserInfo } from '@/api/adminFoundation'
import { toast } from '@/lib/toast'
import { loadAllPages } from '@/utils/pagination'

const auditLevels = [
  { value: 1, label: 'L1: 分队宣传员' },
  { value: 2, label: 'L2: 驻县教师' },
  { value: 3, label: 'L3: 中心宣传员' },
  { value: 4, label: 'L4: 新闻宣传负责人' },
  { value: 5, label: 'L5: 中心负责人' },
]

const showModal = ref(false)
const saving = ref(false)
const optionsLoading = ref(false)
const optionsError = ref('')
let optionsRequestVersion = 0
const form = ref<AuditPermission>({ user_id: 0, audit_level: 1, target_team_id: null })
const users = ref<UserInfo[]>([])
const teams = ref<TeamInfo[]>([])
const levelItems = ref<Record<number, AuditPermission[]>>({})
const levelTotals = ref<Record<number, number>>({})
const pageStates = ref<Record<number, { pageNo: number; pageSize: number; jumpPage: string }>>({})

const getLevelTheme = (level: number) => {
  switch (level) {
    case 0:
      return { container: 'bg-slate-50 border-slate-200', header: 'bg-slate-100/50 border-slate-200 text-slate-900' }
    case 1:
      return { container: 'bg-blue-50 border-blue-200', header: 'bg-blue-100/50 border-blue-200 text-blue-900' }
    case 2:
      return { container: 'bg-emerald-50 border-emerald-200', header: 'bg-emerald-100/50 border-emerald-200 text-emerald-900' }
    case 3:
      return { container: 'bg-purple-50 border-purple-200', header: 'bg-purple-100/50 border-purple-200 text-purple-900' }
    case 4:
      return { container: 'bg-amber-50 border-amber-200', header: 'bg-amber-100/50 border-amber-200 text-amber-900' }
    case 5:
      return { container: 'bg-rose-50 border-rose-200', header: 'bg-rose-100/50 border-rose-200 text-rose-900' }
    default:
      return { container: 'bg-gray-50 border-gray-200', header: 'bg-gray-100/50 border-gray-200 text-gray-900' }
  }
}

const ensurePageStates = () => {
  auditLevels.forEach((level) => {
    if (!pageStates.value[level.value]) {
      pageStates.value[level.value] = { pageNo: 1, pageSize: 10, jumpPage: '1' }
    }
  })
}

const loadLevel = async (levelValue: number) => {
  const state = pageStates.value[levelValue]
  const result = await pageAuditPermissions({
    page_no: state.pageNo,
    page_size: state.pageSize,
    audit_level: levelValue,
  })
  levelItems.value[levelValue] = result.items
  levelTotals.value[levelValue] = result.total
  state.pageNo = result.page_no
  state.pageSize = result.page_size
  state.jumpPage = String(result.page_no)
}

const loadAllLevels = async () => {
  await Promise.all(auditLevels.map((level) => loadLevel(level.value)))
}

const loadOptions = async () => {
  const version = ++optionsRequestVersion
  optionsLoading.value = true
  optionsError.value = ''
  try {
    const [allUsers, dirsRes] = await Promise.all([
      loadAllPages(pageNo => adminFoundationApi.getUsers({ page_no: pageNo, page_size: 100, status: 1 })),
      adminFoundationApi.getDirectories(),
    ])
    if (version !== optionsRequestVersion) return
    users.value = allUsers
    teams.value = dirsRes.teams
  } catch (error) {
    if (version !== optionsRequestVersion) return
    optionsError.value = error instanceof Error ? error.message : '权限选项加载失败，请重试'
  } finally {
    if (version === optionsRequestVersion) optionsLoading.value = false
  }
}

const getLevelItems = (levelValue: number) => levelItems.value[levelValue] || []
const getLevelTotal = (levelValue: number) => levelTotals.value[levelValue] || 0
const getTotalPages = (levelValue: number) => Math.max(1, Math.ceil(getLevelTotal(levelValue) / pageStates.value[levelValue].pageSize))

const changePage = async (levelValue: number, page: number) => {
  const state = pageStates.value[levelValue]
  const totalPages = getTotalPages(levelValue)
  if (page < 1 || page > totalPages || page === state.pageNo) return
  state.pageNo = page
  state.jumpPage = String(page)
  await loadLevel(levelValue)
}

const handleJumpPage = async (levelValue: number) => {
  const state = pageStates.value[levelValue]
  const page = Number(state.jumpPage)
  const totalPages = getTotalPages(levelValue)
  if (!Number.isInteger(page) || page < 1 || page > totalPages) {
    state.jumpPage = String(state.pageNo)
    return
  }
  await changePage(levelValue, page)
}

const onPageSizeChange = async (levelValue: number, val: unknown) => {
  if (!val) return
  const state = pageStates.value[levelValue]
  state.pageSize = Number(val)
  state.pageNo = 1
  state.jumpPage = '1'
  await loadLevel(levelValue)
}

const handleSubmit = async () => {
  if (saving.value) return
  if (!form.value.user_id || !auditLevels.some(level => level.value === form.value.audit_level)) {
    toast.error('请选择用户和人工审核层级')
    return
  }
  if (form.value.audit_level <= 2 && !form.value.target_team_id) {
    toast.error('请选择目标分队')
    return
  }
  saving.value = true
  try {
    await addAuditPermission({ ...form.value, target_team_id: form.value.audit_level > 2 ? null : form.value.target_team_id })
    showModal.value = false
    toast.success('权限已保存')
    await loadAllLevels()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '权限保存失败，请重试')
  } finally {
    saving.value = false
  }
}

const handleDelete = async (id: number) => {
  await deleteAuditPermission(id)
  toast.success('权限已移除')
  await loadAllLevels()
}

const getUserName = (userId: number) => {
  const user = users.value.find((item) => item.id === userId)
  return user ? user.nickname || user.username : '未知用户'
}

const getUserAvatar = (userId: number) => {
  const user = users.value.find((item) => item.id === userId)
  return user?.avatar_url || ''
}

const getTeamName = (teamId: number) => {
  const team = teams.value.find((item) => item.id === teamId)
  return team ? team.team_name : '未知分队'
}

onMounted(async () => {
  ensurePageStates()
  await Promise.all([loadOptions(), loadAllLevels()])
})
onBeforeUnmount(() => { optionsRequestVersion += 1 })
</script>
