<template>
  <Dialog :open="open" @update:open="emit('update:open', $event)">
    <DialogScrollContent class="w-[calc(100%_-_2rem)] max-w-[640px] gap-0 overflow-hidden rounded-lg p-0">
      <DialogHeader class="border-b px-5 py-5 pr-10 sm:px-6">
        <DialogTitle>分队基本信息</DialogTitle>
        <DialogDescription>查看分队资料、指导教师与成员人数</DialogDescription>
      </DialogHeader>

      <div class="max-h-[68vh] overflow-y-auto px-5 py-6 sm:px-6" :aria-busy="loading">
        <div v-if="loading" class="state-panel" role="status">
          <Loader2 class="h-6 w-6 animate-spin" aria-hidden="true" />
          <p>正在加载分队信息...</p>
        </div>

        <div v-else-if="errorMessage" class="state-panel" role="alert">
          <UsersRound class="h-9 w-9 text-muted-foreground" aria-hidden="true" />
          <p class="font-medium text-foreground">{{ notFound ? '分队不存在' : '分队信息加载失败' }}</p>
          <p class="max-w-full break-words text-center text-sm">{{ errorMessage }}</p>
          <Button v-if="teamId !== null" type="button" variant="outline" size="sm" @click="loadTeam">
            <RefreshCw class="mr-2 h-4 w-4" aria-hidden="true" />重新加载
          </Button>
        </div>

        <div v-else-if="team" class="space-y-6">
          <div class="flex items-center gap-4">
            <Avatar class="h-14 w-14 shrink-0">
              <AvatarImage v-if="team.avatar_url" :src="team.avatar_url" :alt="team.team_name" />
              <AvatarFallback class="text-lg">{{ team.team_name?.slice(0, 1) || '队' }}</AvatarFallback>
            </Avatar>
            <div class="min-w-0 space-y-2">
              <h3 class="break-words text-lg font-semibold text-foreground">{{ team.team_name || '未命名分队' }}</h3>
              <span class="status-chip" :class="team.status === 1 ? 'enabled' : 'disabled'">
                {{ team.status === 1 ? '已启用' : '已停用' }}
              </span>
            </div>
          </div>

          <dl class="grid grid-cols-1 gap-x-6 gap-y-5 rounded-lg border bg-muted/20 p-4 sm:grid-cols-2">
            <div class="detail-field">
              <dt>所属区域</dt>
              <dd>{{ team.region || '未填写' }}</dd>
            </div>
            <div class="detail-field">
              <dt>学校名称</dt>
              <dd>{{ team.school_name || '未填写' }}</dd>
            </div>
            <div class="detail-field">
              <dt>驻县教师</dt>
              <dd>{{ team.instructor_name || '未分配' }}</dd>
            </div>
            <div class="detail-field">
              <dt>成员人数</dt>
              <dd aria-live="polite">
                <span v-if="membersLoading" class="text-muted-foreground">加载中...</span>
                <span v-else-if="memberCount !== null">{{ memberCount.toLocaleString() }} 人</span>
                <span v-else class="inline-flex flex-wrap items-center gap-2">
                  <span class="text-muted-foreground">暂不可用</span>
                  <Button type="button" variant="link" size="sm" class="h-auto p-0" @click="retryMembers">
                    重试
                  </Button>
                </span>
              </dd>
            </div>
          </dl>

          <section class="space-y-2" aria-label="分队介绍">
            <h4 class="text-sm font-medium text-muted-foreground">分队介绍</h4>
            <p class="whitespace-pre-wrap break-words text-sm leading-7 text-foreground">{{ team.intro || '暂无分队介绍' }}</p>
          </section>
        </div>

        <div v-else class="state-panel" role="status">
          <UsersRound class="h-9 w-9" aria-hidden="true" />
          <p>请选择要查看的分队</p>
        </div>
      </div>

      <DialogFooter class="border-t px-5 py-4 sm:px-6">
        <Button type="button" variant="outline" @click="emit('update:open', false)">关闭</Button>
      </DialogFooter>
    </DialogScrollContent>
  </Dialog>
</template>

<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { isAxiosError } from 'axios'
import { Loader2, RefreshCw, UsersRound } from 'lucide-vue-next'
import { adminFoundationApi, type TeamInfo } from '@/api/adminFoundation'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogScrollContent,
  DialogTitle,
} from '@/components/ui/dialog'

const props = defineProps<{
  open: boolean
  teamId: number | null
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
}>()

const team = ref<TeamInfo | null>(null)
const loading = ref(false)
const errorMessage = ref('')
const notFound = ref(false)
const memberCount = ref<number | null>(null)
const membersLoading = ref(false)
let requestVersion = 0

function isCurrentRequest(version: number, teamId: number) {
  return version === requestVersion && props.open && props.teamId === teamId
}

async function loadMembers(teamId: number, version: number) {
  membersLoading.value = true
  memberCount.value = null
  try {
    const result = await adminFoundationApi.getTeamMembers(teamId, { page_no: 1, page_size: 1 })
    if (!isCurrentRequest(version, teamId)) return
    memberCount.value = typeof result?.total === 'number' && Number.isFinite(result.total)
      ? Math.max(0, result.total)
      : null
  } catch {
    if (isCurrentRequest(version, teamId)) memberCount.value = null
  } finally {
    if (isCurrentRequest(version, teamId)) membersLoading.value = false
  }
}

function retryMembers() {
  if (props.open && team.value && !membersLoading.value) {
    void loadMembers(team.value.id, requestVersion)
  }
}

async function loadTeam() {
  const version = ++requestVersion
  const teamId = props.teamId
  team.value = null
  memberCount.value = null
  loading.value = false
  membersLoading.value = false
  errorMessage.value = ''
  notFound.value = false
  if (!props.open || teamId === null) return
  if (!Number.isSafeInteger(teamId) || teamId <= 0) {
    notFound.value = true
    errorMessage.value = '分队信息不存在或已被删除。'
    return
  }

  loading.value = true
  void loadMembers(teamId, version)
  try {
    const result = await adminFoundationApi.getTeam(teamId)
    if (!isCurrentRequest(version, teamId)) return
    if (!result || result.id !== teamId) {
      notFound.value = true
      errorMessage.value = '分队信息不存在或已被删除。'
      return
    }
    team.value = result
  } catch (error) {
    if (!isCurrentRequest(version, teamId)) return
    const responseMessage = isAxiosError<{ message?: string }>(error) ? error.response?.data?.message : ''
    const message = responseMessage || (error instanceof Error ? error.message : '')
    notFound.value = (isAxiosError(error) && error.response?.status === 404)
      || /不存在|已删除|not found/i.test(message)
    errorMessage.value = notFound.value
      ? '分队信息不存在或已被删除。'
      : responseMessage || (isAxiosError(error) ? '暂时无法获取分队信息，请稍后重试。' : message)
        || '暂时无法获取分队信息，请稍后重试。'
  } finally {
    if (isCurrentRequest(version, teamId)) loading.value = false
  }
}

watch(() => [props.open, props.teamId] as const, loadTeam, { immediate: true })
onBeforeUnmount(() => { requestVersion += 1 })
</script>

<style scoped lang="scss">
.state-panel {
  display: flex;
  min-height: 220px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #6b7280;
}

.detail-field {
  min-width: 0;
  font-size: 14px;

  dt {
    margin-bottom: 8px;
    color: #6b7280;
  }

  dd {
    overflow-wrap: anywhere;
    color: #111827;
  }
}

.status-chip {
  display: inline-flex;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;

  &.enabled {
    background: #ecfdf5;
    color: #059669;
  }

  &.disabled {
    background: #f3f4f6;
    color: #6b7280;
  }
}
</style>
