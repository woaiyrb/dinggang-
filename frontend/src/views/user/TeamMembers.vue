<template>
  <div class="team-members animate-fade-in-up">
    <div class="member-header-box">
      <div class="info">
        <h3 class="serif-font">{{ teamTitle }}</h3>
        <p>
          当前分队共 {{ totalMembers }} 名成员
          <template v-if="teacherCount">，教师 {{ teacherCount }} 名</template>
          <template v-if="studentCount">，实习生 {{ studentCount }} 名</template>
          <template v-if="team?.instructor_name">，驻县教师：{{ team.instructor_name }}</template>
        </p>
      </div>
      <div class="actions">
        <Button variant="default" :disabled="loading" @click="reloadMembers">
          <RefreshCw class="mr-5 h-4 w-4" :class="{ 'animate-spin': loading }" />
          刷新成员
        </Button>
      </div>
    </div>

    <div class="member-wall-section">
      <div class="member-wall-head">
        <div>
          <div class="member-wall-title">分队成员</div>
          <div class="member-wall-subtitle">所有该分队成员头像在此展示，点击头像可查看下方详细信息。</div>
        </div>
        <div class="member-wall-badge">{{ totalMembers }} 人</div>
      </div>

      <div v-if="memberWall.length" class="member-avatar-wall" aria-label="team members">
        <button
          v-for="member in memberWall"
          :key="member.id"
          type="button"
          class="member-avatar-item"
          :title="displayName(member)"
          @click="openDetail(member)"
        >
          <Avatar class="member-round-avatar" size="base">
            <AvatarImage :src="member.avatar_url || ''" />
            <AvatarFallback>{{ displayName(member).slice(0, 1) }}</AvatarFallback>
          </Avatar>
          <span class="member-avatar-name">{{ displayName(member) }}</span>
        </button>
      </div>
      <div v-else-if="!loading" class="member-wall-empty">
        暂无分队成员
      </div>
    </div>

    <Card class="member-card">
      <CardContent class="p-4">
        <div class="filter-bar mb-20">
          <div class="relative w-[280px]">
            <Search class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
            <Input
              v-model="search"
              placeholder="搜索成员姓名 / 用户名 / 手机号"
              class="pl-9"
            />
          </div>
          <Select v-model="role">
            <SelectTrigger class="w-[150px] ms-[10px]">
              <SelectValue placeholder="角色筛选" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem :value="ALL_ROLES_VALUE">全部角色</SelectItem>
              <SelectItem value="TEACHER">驻县教师</SelectItem>
              <SelectItem value="STUDENT">实习生</SelectItem>
              <SelectItem value="ADMIN">管理员</SelectItem>
            </SelectContent>
          </Select>
        </div>

        <div class="relative w-full overflow-auto border rounded-lg">
          <div v-if="loading" class="absolute inset-0 z-10 flex items-center justify-center bg-background/50">
            <Loader2 class="h-6 w-6 animate-spin text-muted-foreground" />
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead class="min-w-[220px]">成员</TableHead>
                <TableHead class="w-[130px]">分队角色</TableHead>
                <TableHead class="min-w-[180px]">所属分队</TableHead>
                <TableHead class="min-w-[130px]">区域</TableHead>
                <TableHead class="w-[150px]">联系电话</TableHead>
                <TableHead class="w-[100px] text-center">状态</TableHead>
                <TableHead class="w-[110px] text-center">操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              <TableRow v-for="row in members" :key="row.id">
                <TableCell>
                  <div class="user-cell">
                    <Avatar class="h-[38px] w-[38px]">
                      <AvatarImage :src="row.avatar_url || ''" />
                      <AvatarFallback>{{ displayName(row).slice(0, 1) }}</AvatarFallback>
                    </Avatar>
                    <div class="info">
                      <div class="name serif-font">{{ displayName(row) }}</div>
                      <div class="sub">用户名：{{ row.username || '-' }}</div>
                    </div>
                  </div>
                </TableCell>
                <TableCell>
                  <Badge :variant="roleBadgeVariant(row.role_code)" :class="roleBadgeClass(row.role_code)">
                    {{ row.role_name || roleText(row.role_code) }}
                  </Badge>
                </TableCell>
                <TableCell>{{ row.team_name || teamTitle }}</TableCell>
                <TableCell>{{ row.region_name || team?.region || '-' }}</TableCell>
                <TableCell>{{ maskPhone(row.phone) }}</TableCell>
                <TableCell class="text-center">
                  <Badge
                    :variant="row.status === 0 ? 'secondary' : 'default'"
                    :class="row.status !== 0 ? 'bg-green-100 text-green-800 border-green-200 hover:bg-green-100/80' : ''"
                  >
                    {{ row.status === 0 ? '禁用' : '正常' }}
                  </Badge>
                </TableCell>
                <TableCell class="text-center">
                  <Button variant="link" size="sm" @click="openDetail(row)">资料</Button>
                </TableCell>
              </TableRow>
            </TableBody>
          </Table>
        </div>

        <div v-if="!members.length && !loading" class="flex items-center justify-center py-10 text-muted-foreground text-sm">
          暂无分队成员
        </div>

        <div class="flex items-center justify-between mt-[18px]">
          <div class="text-sm text-muted-foreground">
            共 {{ total }} 条
          </div>
          <div class="flex items-center gap-4">
            <div class="flex items-center gap-2 text-sm text-muted-foreground">
              每页
              <Select v-model="pageSize">
                <SelectTrigger class="w-[70px] h-8">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="10">10</SelectItem>
                  <SelectItem value="20">20</SelectItem>
                  <SelectItem value="50">50</SelectItem>
                </SelectContent>
              </Select>
              条
            </div>
            <Pagination v-model:page="pageNo" :total="total" :items-per-page="Number(pageSize)">
              <PaginationContent>
                <PaginationPrevious />
                <template v-for="(p, i) in getPageNumbers()" :key="i">
                  <PaginationEllipsis v-if="p === '...'" />
                  <PaginationItem v-else :value="Number(p)" :is-active="Number(p) === pageNo" size="icon-sm">
                    {{ p }}
                  </PaginationItem>
                </template>
                <PaginationNext />
              </PaginationContent>
            </Pagination>
          </div>
        </div>
      </CardContent>
    </Card>


  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { RefreshCw, Search, Loader2 } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { userContentApi, type TeamOptionInfo, type UserProfileInfo } from '@/api/content'
import { adminFoundationApi } from '@/api/adminFoundation'
import { getStoredUser } from '@/utils/session'
import { getRoleGroup } from '@/utils/roles'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Card, CardContent } from '@/components/ui/card'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  Avatar,
  AvatarFallback,
  AvatarImage,
} from '@/components/ui/avatar'
import { Badge } from '@/components/ui/badge'
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationNext,
  PaginationPrevious,
} from '@/components/ui/pagination'

const ALL_ROLES_VALUE = 'all'

const search = ref('')
const role = ref(ALL_ROLES_VALUE)
const loading = ref(false)
const team = ref<TeamOptionInfo | null>(null)
const members = ref<UserProfileInfo[]>([])
const memberWall = ref<UserProfileInfo[]>([])
const pageNo = ref(1)
const pageSize = ref('10')
const total = ref(0)
const storedUser = getStoredUser()
const route = useRoute()
const router = useRouter()
const isAdminRouteView = computed(() => Boolean(routeTeamId.value && getRoleGroup(storedUser?.role_code) === 'admin'))

const routeTeamId = computed(() => {
  const value = Number(route.params.id)
  return Number.isFinite(value) && value > 0 ? value : null
})
const activeTeamId = computed(() => team.value?.id || routeTeamId.value || storedUser?.team_id || null)
const teamTitle = computed(() => team.value?.team_name || storedUser?.team_name || '我的分队')
const teacherCount = computed(() => memberWall.value.filter((item) => item.role_code === 'TEACHER').length)
const studentCount = computed(() => memberWall.value.filter((item) => item.role_code === 'STUDENT').length)
const totalMembers = computed(() => memberWall.value.length || total.value)

watch([search, role], async () => {
  if (pageNo.value !== 1) {
    pageNo.value = 1
    return
  }
  await reloadMembers()
})

watch([pageNo, pageSize], async () => {
  await loadMembers()
})

onMounted(async () => {
  await loadTeam()
  await reloadMembers()
})

async function loadTeam() {
  if (routeTeamId.value && isAdminRouteView.value) {
    try {
      team.value = await adminFoundationApi.getTeam(routeTeamId.value)
    } catch {
      team.value = null
    }
    return
  }

  if (routeTeamId.value) {
    try {
      team.value = await userContentApi.teamHome(routeTeamId.value)
    } catch {
      team.value = null
    }
    return
  }

  try {
    team.value = await userContentApi.myTeam()
  } catch {
    team.value = null
  }

  if (!team.value && storedUser?.team_id) {
    try {
      team.value = await userContentApi.teamHome(storedUser.team_id)
    } catch {
      team.value = null
    }
  }
}

async function loadMembers() {
  if (!activeTeamId.value) {
    members.value = []
    total.value = 0
    return
  }

  loading.value = true
  try {
    const result = await fetchTeamMembersPage({
      page_no: pageNo.value,
      page_size: Number(pageSize.value),
      keyword: search.value.trim() || undefined,
      role_code: role.value === ALL_ROLES_VALUE ? undefined : role.value,
    })
    members.value = (result.items || []).map(normalizeMember)
    total.value = Number(result.total || 0)
  } catch (error) {
    members.value = []
    total.value = 0
    toast.error(error instanceof Error ? error.message : '加载分队成员失败')
  } finally {
    loading.value = false
  }
}

async function loadMemberWall() {
  if (!activeTeamId.value) {
    memberWall.value = []
    return
  }

  try {
    const allMembers: UserProfileInfo[] = []
    let currentPage = 1
    let totalCount = 0

    do {
      const result = await fetchTeamMembersPage({
        page_no: currentPage,
        page_size: 100,
      })
      const pageItems = (result.items || []).map(normalizeMember)
      allMembers.push(...pageItems)
      totalCount = Number(result.total || allMembers.length || 0)
      currentPage += 1
      if (pageItems.length === 0) break
    } while (allMembers.length < totalCount)

    memberWall.value = allMembers
    if (!total.value) {
      total.value = totalCount || memberWall.value.length || 0
    }
  } catch {
    memberWall.value = []
  }
}

async function reloadMembers() {
  await Promise.all([loadMembers(), loadMemberWall()])
}

async function fetchTeamMembersPage(params: Record<string, unknown>) {
  if (isAdminRouteView.value) {
    return adminFoundationApi.getTeamMembers(Number(activeTeamId.value), params)
  }
  return userContentApi.teamMembers(Number(activeTeamId.value), params)
}

function displayName(member: UserProfileInfo) {
  return member.nickname?.trim() || member.username?.trim() || '成员'
}

function normalizeMember(member: UserProfileInfo): UserProfileInfo {
  return {
    ...member,
    avatar_url: member.avatar_url || member.avatarUrl,
    role_id: member.role_id ?? member.roleId,
    role_code: member.role_code || member.roleCode,
    role_name: member.role_name || member.roleName,
    team_id: member.team_id ?? member.teamId,
    team_name: member.team_name || member.teamName,
    region_id: member.region_id ?? member.regionId,
    region_name: member.region_name || member.regionName,
  }
}

function roleText(roleCode?: string | null) {
  if (roleCode === 'ADMIN') return '管理员'
  if (roleCode === 'TEACHER') return '驻县教师'
  if (roleCode === 'STUDENT') return '实习生'
  return '成员'
}

function roleBadgeVariant(roleCode?: string | null) {
  if (roleCode === 'ADMIN') return 'destructive' as const
  if (roleCode === 'TEACHER') return 'default' as const
  return 'secondary' as const
}

function roleBadgeClass(roleCode?: string | null) {
  if (roleCode === 'TEACHER') return 'bg-yellow-100 text-yellow-800 border-yellow-200 hover:bg-yellow-100/80'
  return ''
}

function getPageNumbers() {
  const totalPages = Math.max(1, Math.ceil(total.value / Number(pageSize.value)))
  const current = pageNo.value
  const pages: (number | string)[] = []

  if (totalPages <= 7) {
    for (let i = 1; i <= totalPages; i += 1) pages.push(i)
    return pages
  }

  pages.push(1)
  if (current > 3) pages.push('...')
  const start = Math.max(2, current - 1)
  const end = Math.min(totalPages - 1, current + 1)
  for (let i = start; i <= end; i += 1) pages.push(i)
  if (current < totalPages - 2) pages.push('...')
  pages.push(totalPages)

  return pages
}

function maskPhone(phone?: string | null) {
  if (!phone) return '-'
  return phone.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2')
}

function openDetail(member: UserProfileInfo) {
  void router.push(`/web/users/${member.id}`)
}
</script>

<style scoped lang="scss">
.team-members {
  .member-header-box {
    padding: 30px;
    border-radius: 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    background: linear-gradient(135deg, var(--primary-color-light) 0%, #fff 100%);

    .info {
      h3 {
        margin: 0;
        color: #0f172a;
        font-size: 20px;
      }

      p {
        font-size: 13px;
        color: #64748b;
        margin-top: 8px;
      }
    }
  }

  .member-wall-section {
    margin: 20px 0 18px;
    padding: 18px 22px;
    border-radius: 18px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    background: linear-gradient(135deg, rgba(var(--primary-color-rgb), 0.08), #fff 72%);
  }

  .member-wall-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 14px;
  }

  .member-wall-title {
    font-size: 20px;
    font-weight: 700;
    color: #0f172a;
  }

  .member-wall-subtitle {
    margin-top: 4px;
    font-size: 13px;
    color: #64748b;
  }

  .member-wall-badge {
    flex-shrink: 0;
    padding: 6px 12px;
    border-radius: 999px;
    background: rgba(var(--primary-color-rgb), 0.12);
    color: var(--primary-color);
    font-size: 12px;
    font-weight: 600;
  }

  .member-avatar-wall {
    display: flex;
    flex-wrap: wrap;
    gap: 18px 18px;
    align-items: flex-start;
    min-height: 76px;
    margin: 0;
    padding: 6px 0 2px;
  }

  .member-avatar-item {
    width: 78px;
    border: 0;
    padding: 0;
    background: transparent;
    color: #334155;
    cursor: pointer;
    display: grid;
    justify-items: center;
    gap: 8px;
    text-align: center;
  }

  .member-round-avatar {
    width: 64px;
    height: 64px;
    border: 3px solid #ffffff;
    border-radius: 999px;
    box-shadow: 0 8px 18px rgba(15, 23, 42, 0.12);
    transition: transform 0.18s ease, box-shadow 0.18s ease;
  }

  .member-avatar-item:hover .member-round-avatar {
    transform: translateY(-2px);
    box-shadow: 0 12px 24px rgba(15, 23, 42, 0.16);
  }

  .member-avatar-name {
    width: 100%;
    color: #475569;
    font-size: 12px;
    line-height: 1.25;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .member-wall-empty {
    padding: 12px 0 4px;
    color: #94a3b8;
    font-size: 13px;
  }

  .member-card {
    border-radius: 20px;
  }

  .user-cell {
    display: flex;
    align-items: center;
    gap: 12px;

    .info {
      .name {
        font-size: 14px;
        font-weight: 600;
        color: #1e293b;
      }

      .sub {
        font-size: 11px;
        color: #94a3b8;
        margin-top: 2px;
      }
    }
  }

  .filter-bar {
    display: flex;
    align-items: center;
  }
}

@media (max-width: 640px) {
  .team-members {
    .member-header-box {
      padding: 22px;
      align-items: flex-start;
      gap: 14px;
      flex-direction: column;
    }

    .member-wall-section {
      padding: 16px;
    }

    .member-wall-head {
      flex-direction: column;
      align-items: flex-start;
    }

    .member-avatar-wall {
      gap: 16px;
      padding-inline: 2px;
    }

    .member-avatar-item {
      width: 64px;
    }

    .member-round-avatar {
      width: 48px;
      height: 48px;
    }
  }
}
</style>
