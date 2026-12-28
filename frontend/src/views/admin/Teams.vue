<template>
  <div class="teams-page">
    <page-header title="分队管理" subtitle="维护分队基础信息、驻县教师与首页优秀团队推荐" />

    <section class="stat-grid">
      <article v-for="item in teamStats" :key="item.label" class="stat-card">
        <div class="stat-icon" :style="{ color: item.color, background: item.bg }">
          <component :is="item.icon" class="w-6 h-6" />
        </div>
        <div>
          <span class="stat-label">{{ item.label }}</span>
          <strong class="stat-value">{{ item.value }}</strong>
          <span class="stat-note">{{ item.note }}</span>
        </div>
      </article>
    </section>

    <section class="flex items-center justify-between mb-4 mt-6">
      <div class="flex flex-wrap items-center gap-2">
        <div class="relative w-[320px]">
          <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground" />
          <Input
            v-model="search"
            placeholder="搜索分队名称、区域、学校"
            class="pl-9 h-[38px]"
            @keyup.enter="handleSearch"
          />
        </div>
        <Button variant="outline" class="h-[38px]" @click="handleSearch">
          <Search class="w-4 h-4 mr-1" />搜索
        </Button>
        <Button variant="outline" class="h-[38px]" @click="handleExport">
          <Download class="w-4 h-4 mr-1" />导出
        </Button>
        <Button variant="outline" class="h-[38px]" @click="fetchTeams">
          <RefreshCw class="w-4 h-4 mr-1" />刷新
        </Button>
      </div>
      <div class="flex items-center gap-2">
        <Button class="h-[38px]" @click="openCreateTeam">
          <Plus class="w-4 h-4 mr-1" />新建分队
        </Button>
      </div>
    </section>

    <div class="bg-white border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-hidden mt-6">
      <div v-if="loading" class="flex items-center justify-center py-20 text-muted-foreground">
        <Loader2 class="w-6 h-6 animate-spin mr-2" />加载中...
      </div>
      <div v-else>
        <table class="w-full text-sm text-gray-700">
          <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
            <tr>
              <th class="py-4 px-4 w-[8%]">头像</th>
              <th class="py-4 px-6 text-left w-[20%]">分队名称</th>
              <th class="py-4 px-4 w-[12%]">所属区域</th>
              <th class="py-4 px-4 w-[15%]">学校名称</th>
              <th class="py-4 px-4 w-[15%]">驻县教师</th>
              <th class="py-4 px-4 w-[10%]">优秀团队展示</th>
              <th class="py-4 px-4 w-[10%]">状态</th>
              <th class="py-4 px-4 w-[10%]">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="team in teamList" :key="team.id" class="border-b hover:bg-[#f9fafb] transition-colors text-center">
              <td class="py-4 px-4">
                <Avatar class="w-8 h-8 mx-auto">
                  <AvatarImage :src="team.avatarUrl" v-if="team.avatarUrl" />
                  <AvatarFallback class="text-xs">{{ team.name.slice(0, 1) }}</AvatarFallback>
                </Avatar>
              </td>
              <td class="py-4 px-6 text-left font-medium">{{ team.name }}</td>
              <td class="py-4 px-4">{{ team.region }}</td>
              <td class="py-4 px-4">{{ team.schoolName || '-' }}</td>
              <td class="py-4 px-4">{{ team.teacher }}</td>
              <td class="py-4 px-4">
                <Badge :variant="team.isFeatured === 1 ? 'default' : 'secondary'">
                  {{ team.isFeatured === 1 ? '已推荐' : '未推荐' }}
                </Badge>
              </td>
              <td class="py-4 px-4">
                <span class="status-chip" :class="team.statusTone">{{ team.statusLabel }}</span>
              </td>
              <td class="py-4 px-4">
                <div class="flex justify-center gap-2">
                  <Button variant="outline" size="icon-sm" title="查看" @click="handleView(team)">
                    <Eye class="w-4 h-4" />
                  </Button>
                  <Button variant="outline" size="icon-sm" title="编辑" @click="handleEdit(team)">
                    <Pencil class="w-4 h-4" />
                  </Button>
                  <Button
                    variant="outline"
                    size="icon-sm"
                    :class="team.isFeatured === 1 ? 'text-amber-600 border-amber-200 hover:bg-amber-50' : ''"
                    :title="team.isFeatured === 1 ? '取消优秀团队' : '标记优秀团队'"
                    @click="handleToggleFeatured(team)"
                  >
                    <Star class="w-4 h-4" />
                  </Button>
                  <Button
                    variant="outline"
                    size="icon-sm"
                    class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700"
                    title="删除"
                    @click="handleDelete(team)"
                  >
                    <Trash2 class="w-4 h-4" />
                  </Button>
                </div>
              </td>
            </tr>
            <tr v-if="!teamList.length">
              <td colspan="8" class="py-12 text-center text-muted-foreground">暂无数据</td>
            </tr>
          </tbody>
        </table>
        
        <div class="flex items-center justify-between p-4 border-t bg-white">
          <div class="text-sm text-muted-foreground min-w-[120px]">
            共 {{ teamPage.total }} 条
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
            <Select :model-value="pageSize" @update:model-value="handlePageSizeChange">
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

    <Dialog v-model:open="teamDialogVisible">
      <DialogContent class="sm:max-w-[560px]">
        <DialogHeader>
          <DialogTitle>{{ editingTeamId ? '编辑分队' : '新建分队' }}</DialogTitle>
        </DialogHeader>
        <div class="grid gap-4 py-2">
          <div class="grid gap-2">
            <Label>分队名称 <span class="text-red-500">*</span></Label>
            <Input v-model="teamForm.team_name" placeholder="请输入分队名称" maxlength="50" />
          </div>
          <div class="grid gap-2">
            <Label>所属区域</Label>
            <Input v-model="teamForm.region" placeholder="例如：石家庄、保定、邯郸" maxlength="50" />
          </div>
          <div class="grid gap-2">
            <Label>学校名称</Label>
            <Input v-model="teamForm.school_name" placeholder="请输入学校名称" maxlength="80" />
          </div>
          <div class="grid gap-2">
            <Label>驻县教师</Label>
            <Select v-model="teamForm.instructor_id">
              <SelectTrigger>
                <SelectValue placeholder="请选择驻县教师" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem
                  v-for="teacher in instructorOptions"
                  :key="teacher.id"
                  :value="teacher.id"
                >
                  {{ formatInstructorLabel(teacher) }}
                </SelectItem>
              </SelectContent>
            </Select>
          </div>
          <div class="grid gap-2">
            <Label>分队简介</Label>
            <textarea
              v-model="teamForm.intro"
              class="flex w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
              :rows="4"
              maxlength="300"
              placeholder="简单介绍分队定位、实践地点或成员情况"
            />
            <span class="text-xs text-muted-foreground text-right">{{ (teamForm.intro || '').length }}/300</span>
          </div>
          <div class="grid gap-2">
            <Label>状态</Label>
            <RadioGroup v-model="teamForm.status" class="flex gap-4">
              <div class="flex items-center gap-2">
                <RadioGroupItem :value="1" id="team-status-1" />
                <Label for="team-status-1">启用</Label>
              </div>
              <div class="flex items-center gap-2">
                <RadioGroupItem :value="0" id="team-status-0" />
                <Label for="team-status-0">停用</Label>
              </div>
            </RadioGroup>
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="teamDialogVisible = false">取消</Button>
          <Button :disabled="savingTeam" @click="submitTeam">
            <Loader2 v-if="savingTeam" class="w-4 h-4 animate-spin mr-1" />
            保存
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>

    <Dialog v-model:open="featuredDialogVisible">
      <DialogContent class="sm:max-w-[500px]">
        <DialogHeader>
          <DialogTitle>标记优秀团队</DialogTitle>
        </DialogHeader>
        <div class="grid gap-4 py-2">
          <div class="grid gap-2">
            <Label>分队名称</Label>
            <Input :model-value="featuredForm.teamName" disabled />
          </div>
          <div class="grid gap-2">
            <Label>展示图片 <span class="text-red-500">*</span></Label>
            <div class="featured-upload-wrapper">
              <div
                class="featured-uploader"
                @click="featuredInputRef?.click()"
              >
                <div v-if="featuredForm.imageUrl" class="image-preview-box">
                  <img :src="featuredForm.imageUrl" class="featured-image-preview" />
                  <div class="preview-mask">
                    <Upload class="w-5 h-5" />
                    <span>重新上传</span>
                  </div>
                </div>
                <div v-else class="upload-placeholder">
                  <Plus class="upload-icon" />
                  <div class="upload-text">点击上传展示图片</div>
                </div>
              </div>
              <input
                ref="featuredInputRef"
                type="file"
                accept="image/png,image/jpeg,image/webp"
                class="hidden"
                @change="handleFeaturedImageChange"
              />
              <div class="upload-tip">
                支持 JPG、PNG、WebP，大小不超过 5MB。该图片用于首页"优秀团队"展示。
              </div>
            </div>
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="featuredDialogVisible = false">取消</Button>
          <Button :disabled="submittingFeatured || !featuredForm.imageUrl" @click="submitFeatured">
            <Loader2 v-if="submittingFeatured" class="w-4 h-4 animate-spin mr-1" />
            确定
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Eye, Pencil, Star, Trash2, Search, Download, RefreshCw, Plus, Upload, Loader2, Users, XCircle, User, ChevronLeft, ChevronRight } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import PageHeader from '@/components/PageHeader.vue'
import { adminFoundationApi, type TeamInfo, type TeamRequest, type UserInfo } from '@/api/adminFoundation'
import { loadAllPages } from '@/utils/pagination'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
} from '@/components/ui/dialog'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  RadioGroup,
  RadioGroupItem,
} from '@/components/ui/radio-group'
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationPrevious,
  PaginationNext,
  PaginationEllipsis,
} from '@/components/ui/pagination'

interface TeamRow {
  id: number
  name: string
  region: string
  schoolName: string
  teacher: string
  instructorId?: number
  intro: string
  status: number
  statusLabel: string
  statusTone: 'enabled' | 'disabled'
  isFeatured: number
  featuredImageUrl: string
  avatarUrl: string
}

const loading = ref(false)
const router = useRouter()
const search = ref('')
const pageSize = ref(10)
const pageNo = ref(1)
const rawTeams = ref<TeamInfo[]>([])
const instructorOptions = ref<UserInfo[]>([])
const teamDialogVisible = ref(false)
const savingTeam = ref(false)
const editingTeamId = ref<number | null>(null)
const featuredInputRef = ref<HTMLInputElement | null>(null)
const teamPage = ref({
  page_no: 1,
  page_size: 10,
  total: 0,
})

const teamForm = reactive({
  team_name: '',
  region: '',
  school_name: '',
  instructor_id: undefined as number | undefined,
  intro: '',
  status: 1,
})

const teamList = computed<TeamRow[]>(() =>
  rawTeams.value.map((team) => ({
    id: team.id,
    name: team.team_name,
    region: team.region || '-',
    schoolName: team.school_name || '',
    teacher: team.instructor_name || '-',
    instructorId: team.instructor_id || undefined,
    intro: team.intro || '',
    status: team.status,
    statusLabel: team.status === 1 ? '已启用' : '已停用',
    statusTone: team.status === 1 ? 'enabled' : 'disabled',
    isFeatured: team.is_featured || 0,
    featuredImageUrl: team.featured_image_url || '',
    avatarUrl: team.avatar_url || '',
  })),
)

const totalPages = computed(() => Math.max(1, Math.ceil(teamPage.value.total / pageSize.value)))

const visiblePages = computed(() => {
  const t = totalPages.value
  const current = pageNo.value
  const range: (number | string)[] = []
  if (t <= 7) {
    for (let i = 1; i <= t; i++) range.push(i)
    return range
  }
  range.push(1)
  if (current - 1 > 2) range.push('...')
  const start = Math.max(2, current - 1)
  const end = Math.min(t - 1, current + 1)
  for (let i = start; i <= end; i++) range.push(i)
  if (current + 1 < t - 1) range.push('...')
  range.push(t)
  return range
})

const teamStats = computed(() => {
  const enabledCount = rawTeams.value.filter((team) => team.status === 1).length
  const disabledCount = rawTeams.value.filter((team) => team.status !== 1).length
  const featuredCount = rawTeams.value.filter((team) => team.is_featured === 1).length
  return [
    { label: '分队总数', value: teamPage.value.total, note: '后端分页总量', icon: Users, color: '#20c75a', bg: '#dcf8e7' },
    { label: '本页启用', value: enabledCount, note: '当前页真实状态', icon: User, color: '#2f93ee', bg: '#e4f2ff' },
    { label: '本页停用', value: disabledCount, note: '当前页真实状态', icon: XCircle, color: '#f09600', bg: '#fff1d9' },
    { label: '本页优秀团队', value: featuredCount, note: '优秀团队标记', icon: Star, color: '#8738e8', bg: '#f0e2ff' },
  ]
})

const jumpPage = ref('1')

const fetchTeams = async () => {
  loading.value = true
  try {
    const result = await adminFoundationApi.getTeams({
      page_no: pageNo.value,
      page_size: pageSize.value,
      keyword: search.value.trim() || undefined,
    })
    rawTeams.value = result.items
    teamPage.value = {
      page_no: result.page_no,
      page_size: result.page_size,
      total: result.total,
    }
    jumpPage.value = String(result.page_no)
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '分队列表加载失败')
  } finally {
    loading.value = false
  }
}

const changePage = (p: number) => {
  if (p < 1 || p > totalPages.value || p === pageNo.value) return
  pageNo.value = p
  fetchTeams()
}

const handleJumpPage = () => {
  const p = Number(jumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > totalPages.value) {
    jumpPage.value = String(pageNo.value)
    return
  }
  changePage(p)
}

const fetchInstructorOptions = async () => {
  try {
    const teacherGroups = await Promise.all(['TEACHER', 'INSTRUCTOR'].map(roleCode =>
      loadAllPages(pageNo => adminFoundationApi.getUsers({ page_no: pageNo, page_size: 100, role_code: roleCode })),
    ))
    instructorOptions.value = teacherGroups.flat()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '驻县教师选项加载失败')
  }
}

const handleSearch = () => {
  pageNo.value = 1
  fetchTeams()
}

const handlePageSizeChange = (val: unknown) => {
  pageSize.value = Number(val)
  pageNo.value = 1
  fetchTeams()
}

const escapeCsvCell = (value: string | number) => {
  const text = String(value ?? '')
  return /[",\n\r]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text
}

const handleExport = () => {
  const headers = ['分队名称', '所属区域', '学校名称', '驻县教师', '优秀团队展示', '状态']
  const rows = teamList.value.map((team) => [
    team.name,
    team.region,
    team.schoolName || '-',
    team.teacher,
    team.isFeatured === 1 ? '已推荐' : '未推荐',
    team.statusLabel,
  ])
  const csv = [headers, ...rows].map((row) => row.map(escapeCsvCell).join(',')).join('\n')
  const blob = new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8;' })
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `teams-${new Date().toISOString().slice(0, 10)}.csv`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
  toast.success('当前页分队数据已导出')
}

const handleView = (team: TeamRow) => {
  void router.push(`/web/teams/${team.id}`)
}

const openCreateTeam = () => {
  editingTeamId.value = null
  Object.assign(teamForm, {
    team_name: '',
    region: '',
    school_name: '',
    instructor_id: undefined,
    intro: '',
    status: 1,
  })
  teamDialogVisible.value = true
}

const handleEdit = (team: TeamRow) => {
  editingTeamId.value = team.id
  Object.assign(teamForm, {
    team_name: team.name,
    region: team.region !== '-' ? team.region : '',
    school_name: team.schoolName || '',
    instructor_id: team.instructorId,
    intro: team.intro || '',
    status: team.status,
  })
  teamDialogVisible.value = true
}

const submitTeam = async () => {
  const teamName = teamForm.team_name.trim()
  if (!teamName) {
    toast.warning('请输入分队名称')
    return
  }
  const payload: TeamRequest = {
    team_name: teamName,
    region: teamForm.region.trim() || null,
    school_name: teamForm.school_name.trim() || null,
    instructor_id: teamForm.instructor_id || null,
    intro: teamForm.intro.trim() || null,
    status: teamForm.status,
  }
  savingTeam.value = true
  try {
    if (editingTeamId.value) {
      await adminFoundationApi.updateTeam(editingTeamId.value, payload)
      toast.success('分队已更新')
    } else {
      await adminFoundationApi.createTeam(payload)
      toast.success('新建分队成功')
      pageNo.value = 1
    }
    teamDialogVisible.value = false
    await fetchTeams()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '保存分队失败')
  } finally {
    savingTeam.value = false
  }
}

const handleDelete = async (team: TeamRow) => {
  await confirm(`确认删除分队"${team.name}"吗？`, '删除分队', { confirmButtonText: '确定', cancelButtonText: '取消' })
  await adminFoundationApi.deleteTeam(team.id)
  toast.success('分队已删除')
  await fetchTeams()
}

const featuredDialogVisible = ref(false)
const submittingFeatured = ref(false)
const featuredForm = reactive({
  id: 0,
  teamName: '',
  imageUrl: '',
})

const handleFeaturedImageChange = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    toast.warning('展示图片仅支持 JPG、PNG 或 WebP')
    return
  }
  if (file.size / 1024 / 1024 > 5) {
    toast.warning('展示图片大小不能超过 5MB')
    return
  }
  submittingFeatured.value = true
  try {
    const form = new FormData()
    form.append('file', file)
    form.append('biz_type', 'team-featured')
    const result = await adminFoundationApi.uploadAttachment(form)
    featuredForm.imageUrl = result.url
    toast.success('展示图片已上传')
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '展示图片上传失败')
  } finally {
    submittingFeatured.value = false
  }
}

const submitFeatured = async () => {
  if (!featuredForm.imageUrl) {
    toast.warning('请先上传展示图片')
    return
  }
  submittingFeatured.value = true
  try {
    await adminFoundationApi.updateTeamFeatured(featuredForm.id, 1, featuredForm.imageUrl)
    toast.success(`分队"${featuredForm.teamName}"已标记为优秀团队`)
    featuredDialogVisible.value = false
    await fetchTeams()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '操作失败')
  } finally {
    submittingFeatured.value = false
  }
}

const handleToggleFeatured = async (team: TeamRow) => {
  if (team.isFeatured === 1) {
    await confirm(`确认取消分队"${team.name}"的优秀团队标记吗？`, '取消优秀团队', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    })
    await adminFoundationApi.updateTeamFeatured(team.id, 0, '')
    toast.success(`分队"${team.name}"已取消优秀团队`)
    await fetchTeams()
    return
  }
  Object.assign(featuredForm, {
    id: team.id,
    teamName: team.name,
    imageUrl: team.featuredImageUrl || '',
  })
  featuredDialogVisible.value = true
}

const formatInstructorLabel = (teacher: UserInfo) => {
  const phone = teacher.phone ? ` / ${teacher.phone}` : ''
  return `${teacher.nickname || teacher.username}（${teacher.username}${phone}）`
}

onMounted(() => {
  void fetchTeams()
  void fetchInstructorOptions()
})
</script>

<style scoped lang="scss">
.teams-page {
  color: #111827;

  :deep(.page-header) {
    margin-bottom: 24px;
  }
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  display: flex;
  min-height: 112px;
  align-items: center;
  gap: 16px;
  padding: 20px;
  border: 1px solid #e7ebf0;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.035);
}

.stat-icon {
  width: 50px;
  height: 50px;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 14px;
}

.stat-label,
.stat-note {
  display: block;
  color: #6b7280;
  font-size: 13px;
}

.stat-value {
  display: block;
  margin: 7px 0 5px;
  color: #111827;
  font-size: 26px;
  font-weight: 800;
  line-height: 1;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-top: 20px;
  padding: 18px;
  border: 1px solid #e7ebf0;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.03);
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.table-card {
  margin-top: 16px;
  border: 1px solid #e7ebf0;
  border-radius: 10px;
  background: #fff;
  overflow: hidden;
}

.pagination-row {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding: 18px;
  border-top: 1px solid #e7ebf0;
}

.status-chip {
  display: inline-flex;
  align-items: center;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;

  &.enabled {
    background: #daf9e6;
    color: #16a34a;
  }

  &.disabled {
    background: #fff1d9;
    color: #f09600;
  }
}

.row-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.featured-upload-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 100%;
}

.featured-uploader {
  width: 100%;
  overflow: hidden;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s;

  &:hover {
    border-color: #409eff;
  }
}

.image-preview-box {
  width: 100%;
  height: 180px;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;

  &:hover .preview-mask {
    opacity: 1;
  }
}

.featured-image-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.preview-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 8px;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  opacity: 0;
  transition: opacity 0.2s;
}

.upload-placeholder {
  width: 100%;
  height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 12px;
  background: #fafafa;
  color: #909399;
}

.upload-icon {
  font-size: 28px;
}

.upload-tip {
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
}

.team-avatar-preview {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  overflow: hidden;
  border: 1px dashed #dcdfe6;
  cursor: pointer;
  flex-shrink: 0;
  transition: border-color 0.2s;

  &:hover {
    border-color: var(--primary-color, #409eff);
  }
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .team-search {
    max-width: none;
  }

  .toolbar-actions {
    flex-wrap: wrap;
  }
}
</style>
