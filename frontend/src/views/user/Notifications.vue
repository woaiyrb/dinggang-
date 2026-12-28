<template>
  <div class="user-notifications">
    <div class="grid grid-cols-12 gap-6">
      <div class="col-span-9">
        <Card class="notify-card">
          <CardContent class="p-4">
            <Tabs v-model="activeTab" @update:model-value="setActiveTab" class="ops-tabs mb-20">
              <TabsList class="tabs-list">
                <TabsTrigger
                  v-for="tab in tabs"
                  :key="tab.key"
                  :value="tab.key"
                >
                  {{ tab.label }}
                  <span
                    v-if="tab.count > 0"
                    class="ml-1 inline-flex items-center justify-center rounded-full bg-red-500 px-1.5 py-0.5 text-xs font-bold text-white"
                    style="transform: scale(0.85); transform-origin: left center;"
                  >
                    {{ tab.count > 99 ? '99+' : tab.count }}
                  </span>
                </TabsTrigger>
              </TabsList>
            </Tabs>

            <div class="action-bar mb-20">
              <div class="flex items-center gap-2">
                <Checkbox
                  :checked="allVisibleSelectedState"
                  :disabled="items.length === 0"
                  @update:checked="toggleVisibleSelection"
                />
                <span class="text-sm">全选</span>
              </div>
              <Button
                variant="outline"
                size="sm"
                class="rounded-full ml-15"
                :disabled="selectedUnreadCount === 0 || marking"
                @click="markSelectedRead"
              >
                <Loader2 v-if="marking" class="mr-2 h-4 w-4 animate-spin" />
                批量标为已读
              </Button>
              <Button variant="ghost" size="sm" :disabled="selectedIds.length === 0" @click="clearSelection">
                清空选择
              </Button>
              <Button
                variant="ghost"
                size="sm"
                class="text-red-600 hover:bg-red-50 hover:text-red-700"
                :disabled="selectedIds.length === 0 || deleting"
                @click="deleteSelected"
              >
                <Loader2 v-if="deleting" class="mr-2 h-4 w-4 animate-spin" />
                删除
              </Button>
              <div class="ml-auto flex items-center gap-2">
                <Select v-model="sort" @update:model-value="handleSortChange">
                  <SelectTrigger class="w-[120px]">
                    <SelectValue placeholder="排序方式" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="new">最新</SelectItem>
                    <SelectItem value="old">最早</SelectItem>
                    <SelectItem value="unread">未读优先</SelectItem>
                    <SelectItem value="read">已读优先</SelectItem>
                  </SelectContent>
                </Select>
              </div>
            </div>

            <div class="notify-list relative">
              <div v-if="loading" class="absolute inset-0 z-10 flex items-center justify-center bg-background/50">
                <Loader2 class="h-8 w-8 animate-spin text-muted-foreground" />
              </div>
              <div v-if="notifications.length === 0" class="flex items-center justify-center py-10 text-sm text-muted-foreground">
                暂无通知
              </div>
              <div class="notify-group" v-for="group in notifications" :key="group.date">
                <div class="group-date">{{ group.date }}</div>
                <div
                  class="notify-item"
                  v-for="n in group.items"
                  :key="n.id"
                  :class="{ unread: n.unread, selected: selectedIds.includes(n.id) }"
                  @click="openDetail(n)"
                >
                  <span class="mr-15 flex items-center" @click.stop>
                    <Checkbox :checked="selectedIds.includes(n.id)" @update:checked="toggleItemSelection(n.id, Boolean($event))" />
                  </span>
                  <div class="icon-wrap" :style="{ color: n.color, backgroundColor: n.bg }">
                    <component :is="resolveIcon(n.icon)" class="h-5 w-5" />
                  </div>
                  <button
                    class="star-toggle"
                    :class="{ active: isImportant(`notification-${n.id}`) }"
                    type="button"
                    title="标为重点通知"
                    @click.stop="toggleImportant(`notification-${n.id}`)"
                  >
                    <Star class="h-4 w-4" />
                  </button>
                  <div class="content">
                    <div class="title-row">
                      <span class="title">{{ n.title }}</span>
                      <Badge :class="tagBadgeClass(n.tagType)" class="ml-10">{{ n.tag }}</Badge>
                      <span v-if="n.unread" class="unread-dot"></span>
                    </div>
                    <p class="desc">{{ n.desc }}</p>
                    <div class="meta">
                      <span class="publisher">发布者：{{ n.publisher }}</span>
                      <span class="time">{{ n.time }}</span>
                    </div>
                  </div>
                  <ArrowRight class="arrow-right h-4 w-4" />
                </div>
              </div>

              <div v-if="currentTotal > pageSize" class="pagination-wrap">
                <Pagination v-model:page="pageNo" :total="currentTotal" :items-per-page="pageSize">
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

      <div class="col-span-3 sticky top-[80px] self-start">
        <div class="side-section">
          <div class="section-header">
            <h3>重点标记</h3>
            <span class="text-xs text-muted-foreground">{{ importantItems.length }} 条</span>
          </div>
          <div v-if="importantItems.length === 0" class="mt-20 text-center text-sm text-muted-foreground py-8">
            暂无重点标记的通知
          </div>
          <div v-else class="important-list mt-20">
            <div
              v-for="item in importantItems"
              :key="item.id"
              class="important-item"
              @click="openDetail(item)"
            >
              <div class="important-icon" :style="{ color: item.color, backgroundColor: item.bg }">
                <component :is="resolveIcon(item.icon)" class="h-4 w-4" />
              </div>
              <div class="important-content">
                <div class="important-title">{{ item.title }}</div>
                <div class="important-time">{{ item.time }}</div>
              </div>
              <button
                class="important-unstar"
                type="button"
                title="取消重点标记"
                @click.stop="toggleImportant(`notification-${item.id}`)"
              >
                <Star class="h-3.5 w-3.5" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <Sheet v-model:open="detailVisible">
      <SheetContent class="sm:max-w-[420px]">
        <SheetHeader>
          <SheetTitle>通知详情</SheetTitle>
        </SheetHeader>
        <template v-if="currentDetail">
          <div class="detail-head">
            <Badge :class="tagBadgeClass(currentDetail.tagType)">{{ currentDetail.tag }}</Badge>
            <span v-if="currentDetail.unread" class="detail-unread">未读</span>
            <span v-else class="detail-read">已读</span>
          </div>
          <h2 class="mt-4 text-lg font-semibold">{{ currentDetail.title }}</h2>
          <p class="detail-content">{{ currentDetail.desc }}</p>
          <div class="detail-meta">
            <span>发布者：{{ currentDetail.publisher }}</span>
            <span>{{ currentDetail.time }}</span>
          </div>
          <Button v-if="canOpenBiz(currentDetail)" class="mt-20 w-full" @click="openBiz(currentDetail)">
            查看关联稿件
          </Button>
        </template>
      </SheetContent>
    </Sheet>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, ref, watch, type Component } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import {
  userContentApi,
  type NotificationInfo,
} from '@/api/content'
import {
  Bell,
  ArrowRight,
  Star,
  MessageSquare,
  Heart,
  FileText,
  School,
  Loader2,
  AtSign,
} from 'lucide-vue-next'
import { Button } from '@/components/ui/button'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Card, CardContent } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Checkbox } from '@/components/ui/checkbox'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
} from '@/components/ui/sheet'
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationNext,
  PaginationPrevious,
} from '@/components/ui/pagination'

type TabKey = 'reply' | 'mention' | 'like' | 'system'
type SortKey = 'new' | 'old' | 'unread' | 'read'
type CheckboxCheckedState = boolean | 'indeterminate'

type NotificationItem = {
  id: number
  title: string
  desc: string
  publisher: string
  time: string
  rawTime: string
  tag: string
  tagType: '' | 'success' | 'warning' | 'info' | 'primary' | 'danger'
  icon: string
  color: string
  bg: string
  unread: boolean
  category: TabKey
  bizType: string
  bizId?: number | null
}

type TabStat = {
  total: number
  unread: number
}

const iconMap: Record<string, Component> = {
  Document: markRaw(FileText),
  ChatDotRound: markRaw(MessageSquare),
  School: markRaw(School),
  Bell: markRaw(Bell),
  Heart: markRaw(Heart),
  AtSign: markRaw(AtSign),
}
const resolveIcon = (name: string): Component => iconMap[name] ?? markRaw(Bell)

const tagBadgeClass = (tagType: string): string => {
  const map: Record<string, string> = {
    success: 'bg-green-100 text-green-800 border-green-200 hover:bg-green-100/80',
    warning: 'bg-yellow-100 text-yellow-800 border-yellow-200 hover:bg-yellow-100/80',
    info: 'bg-blue-100 text-blue-800 border-blue-200 hover:bg-blue-100/80',
    primary: 'bg-indigo-100 text-indigo-800 border-indigo-200 hover:bg-indigo-100/80',
    danger: 'bg-red-100 text-red-800 border-red-200 hover:bg-red-100/80',
    '': 'bg-gray-100 text-gray-800 border-gray-200 hover:bg-gray-100/80',
  }
  return map[tagType] || map['']
}

const router = useRouter()

const activeTab = ref<TabKey>('system')
const sort = ref<SortKey>('new')
const loading = ref(false)
const marking = ref(false)
const deleting = ref(false)
const rawNotifications = ref<NotificationInfo[]>([])
const tabStats = ref<Record<TabKey, TabStat>>({
  system: { total: 0, unread: 0 },
  reply: { total: 0, unread: 0 },
  mention: { total: 0, unread: 0 },
  like: { total: 0, unread: 0 },
})
const importantIds = ref<string[]>([])
const selectedIds = ref<number[]>([])
const pageNo = ref(1)
const pageSize = ref(10)
const currentTotal = ref(0)
const detailVisible = ref(false)
const currentDetail = ref<NotificationItem | null>(null)

const typeLabels: Record<string, string> = {
  article: '稿件通知',
  article_audit: '稿件审核',
  article_comment: '回复我的',
  article_like: '收到的赞',
  article_mention: '提到我的',
  article_publish: '稿件发布',
  article_delete: '稿件删除',
  audit: '审核通知',
  comment: '评论通知',
  system: '系统通知',
  team: '分队通知',
  comment_audit: '评论审核',
}

const items = computed(() => rawNotifications.value.map(toItem))

const notifications = computed(() => {
  const groups = new Map<string, NotificationItem[]>()
  items.value.forEach(item => {
    const key = item.rawTime ? item.rawTime.slice(0, 10) : '更早'
    groups.set(key, [...(groups.get(key) || []), item])
  })
  return Array.from(groups.entries()).map(([date, groupItems]) => ({ date, items: groupItems }))
})

const pagedIds = computed(() => items.value.map(item => item.id))
const pagedSelectedCount = computed(() => pagedIds.value.filter(id => selectedIds.value.includes(id)).length)
const allVisibleSelectedState = computed<CheckboxCheckedState>(() => {
  if (pagedIds.value.length === 0 || pagedSelectedCount.value === 0) return false
  return pagedSelectedCount.value === pagedIds.value.length ? true : 'indeterminate'
})

const selectedUnreadIds = computed(() => {
  const selected = new Set(selectedIds.value)
  return rawNotifications.value
    .filter(item => selected.has(item.id) && item.is_read !== 1)
    .map(item => item.id)
})
const selectedUnreadCount = computed(() => selectedUnreadIds.value.length)

const tabs = computed(() => ([
  buildTab('system', '系统通知', 'Bell', '#2ecc71'),
  buildTab('reply', '回复我的', 'ChatDotRound', '#3498db'),
  buildTab('mention', '提到我的', 'AtSign', '#8b5cf6'),
  buildTab('like', '收到的赞', 'Heart', '#ef4444'),
]))

const buildTab = (key: TabKey, label: string, icon: string, color: string) => ({
  key,
  label,
  icon,
  color,
  total: tabStats.value[key]?.total || 0,
  count: tabStats.value[key]?.unread || 0,
})

const isTabKey = (value: string | number): value is TabKey =>
  value === 'reply' || value === 'mention' || value === 'like' || value === 'system'

const resetPage = () => {
  pageNo.value = 1
}

const clearSelection = () => {
  selectedIds.value = []
}

const setActiveTab = (key: string | number) => {
  if (!isTabKey(key)) return
  activeTab.value = key
  clearSelection()
  resetPage()
  void loadData()
}

const handleSortChange = () => {
  clearSelection()
  resetPage()
  void loadData()
}

const toggleVisibleSelection = (checked: CheckboxCheckedState) => {
  selectedIds.value = checked === true
    ? Array.from(new Set([...selectedIds.value, ...pagedIds.value]))
    : selectedIds.value.filter(id => !pagedIds.value.includes(id))
}

const toggleItemSelection = (id: number, checked: boolean) => {
  if (checked) {
    if (!selectedIds.value.includes(id)) selectedIds.value.push(id)
  } else {
    selectedIds.value = selectedIds.value.filter(item => item !== id)
  }
}

const IMPORTANT_STORAGE_KEY = 'important_notification_ids'
const IMPORTANT_DATA_KEY = 'important_notification_data'

const importantItemsData = ref<NotificationItem[]>([])

const loadImportantIds = () => {
  try {
    const parsed = JSON.parse(localStorage.getItem(IMPORTANT_STORAGE_KEY) || '[]')
    importantIds.value = Array.isArray(parsed) ? parsed.filter(item => typeof item === 'string') : []
  } catch {
    importantIds.value = []
  }
}

const loadImportantData = () => {
  try {
    const parsed = JSON.parse(localStorage.getItem(IMPORTANT_DATA_KEY) || '[]')
    importantItemsData.value = Array.isArray(parsed) ? parsed : []
  } catch {
    importantItemsData.value = []
  }
}

const saveImportantIds = () => {
  localStorage.setItem(IMPORTANT_STORAGE_KEY, JSON.stringify(importantIds.value))
}

const saveImportantData = () => {
  localStorage.setItem(IMPORTANT_DATA_KEY, JSON.stringify(importantItemsData.value))
}

const isImportant = (id: string) => importantIds.value.includes(id)

const toggleImportant = (id: string) => {
  if (isImportant(id)) {
    importantIds.value = importantIds.value.filter(item => item !== id)
    importantItemsData.value = importantItemsData.value.filter(item => `notification-${item.id}` !== id)
  } else {
    importantIds.value = [...importantIds.value, id]
    const matched = items.value.find(item => `notification-${item.id}` === id)
    if (matched) {
      importantItemsData.value = [...importantItemsData.value, matched]
    }
  }
  saveImportantIds()
  saveImportantData()
}

const syncImportantData = () => {
  const ids = new Set(importantIds.value)
  const currentMap = new Map(importantItemsData.value.map(item => [`notification-${item.id}`, item]))
  items.value.forEach(item => {
    const key = `notification-${item.id}`
    if (ids.has(key)) {
      currentMap.set(key, item)
    }
  })
  importantItemsData.value = Array.from(currentMap.values())
  saveImportantData()
}

const notificationQuery = (category: TabKey, unreadOnly?: boolean) => ({
  page_no: category === activeTab.value && !unreadOnly ? pageNo.value : 1,
  page_size: category === activeTab.value && !unreadOnly ? pageSize.value : 1,
  category,
  sort: category === activeTab.value && !unreadOnly ? sort.value : 'new',
  unread_only: unreadOnly || undefined,
  exclude_platform_announcement: true,
})

const loadTabStats = async () => {
  const categories: TabKey[] = ['system', 'reply', 'mention', 'like']
  const results = await Promise.all(categories.flatMap(category => [
    userContentApi.notifications(notificationQuery(category)),
    userContentApi.notifications(notificationQuery(category, true)),
  ]))

  const nextStats = {} as Record<TabKey, TabStat>
  categories.forEach((category, index) => {
    const totalResult = results[index * 2]
    const unreadResult = results[index * 2 + 1]
    nextStats[category] = {
      total: Number(totalResult.total || 0),
      unread: Number(unreadResult.total || 0),
    }
  })
  tabStats.value = nextStats
}

const loadData = async () => {
  loading.value = true
  try {
    const page = await userContentApi.notifications({
      page_no: pageNo.value,
      page_size: pageSize.value,
      category: activeTab.value,
      sort: sort.value,
      exclude_platform_announcement: true,
    })
    rawNotifications.value = page.items || []
    currentTotal.value = Number(page.total || 0)
    selectedIds.value = selectedIds.value.filter(id => rawNotifications.value.some(item => item.id === id))
    await loadTabStats()
    syncImportantData()
    emitUnreadCount()
  } finally {
    loading.value = false
  }
}

const openDetail = async (item: NotificationItem) => {
  currentDetail.value = item
  detailVisible.value = true
  if (item.unread) {
    await markRead(item.id, false)
  }
}

const markRead = async (id: number, showToast = true) => {
  const item = rawNotifications.value.find(notification => notification.id === id)
  if (!item || item.is_read === 1) return
  await userContentApi.markNotificationRead(id)
  item.is_read = 1
  item.read_time = new Date().toISOString()
  if (currentDetail.value?.id === id) {
    currentDetail.value = toItem(item)
  }
  adjustUnreadStats(activeTab.value, -1)
  emitUnreadCount()
  if (showToast) toast.success('已标记为已读')
}

const markSelectedRead = async () => {
  const ids = selectedUnreadIds.value
  if (ids.length === 0) return

  marking.value = true
  try {
    const results = await Promise.allSettled(
      ids.map(async id => {
        await userContentApi.markNotificationRead(id)
        return id
      }),
    )
    const successIds = results
      .filter((result): result is PromiseFulfilledResult<number> => result.status === 'fulfilled')
      .map(result => result.value)
    const failedCount = results.length - successIds.length
    if (successIds.length === 0) {
      toast.error('批量标记失败，请稍后重试')
      return
    }

    const successSet = new Set(successIds)
    const readTime = new Date().toISOString()
    rawNotifications.value.forEach(item => {
      if (successSet.has(item.id)) {
        item.is_read = 1
        item.read_time = readTime
      }
    })
    selectedIds.value = selectedIds.value.filter(id => !successSet.has(id))
    if (currentDetail.value && successSet.has(currentDetail.value.id)) {
      const detailSource = rawNotifications.value.find(item => item.id === currentDetail.value?.id)
      currentDetail.value = detailSource ? toItem(detailSource) : currentDetail.value
    }
    adjustUnreadStats(activeTab.value, -successIds.length)
    emitUnreadCount()

    if (failedCount > 0) {
      toast.warning(`已标记 ${successIds.length} 条，${failedCount} 条失败`)
    } else {
      toast.success(`已标记 ${successIds.length} 条通知为已读`)
    }
  } finally {
    marking.value = false
  }
}

const deleteSelected = async () => {
  const ids = [...selectedIds.value]
  if (ids.length === 0) return

  try {
    await confirm(`确认删除选中的 ${ids.length} 条通知吗？`, '删除通知', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  deleting.value = true
  try {
    const results = await Promise.allSettled(
      ids.map(async id => {
        await userContentApi.deleteNotification(id)
        return id
      }),
    )
    const successIds = results
      .filter((result): result is PromiseFulfilledResult<number> => result.status === 'fulfilled')
      .map(result => result.value)
    const failedCount = results.length - successIds.length
    if (successIds.length === 0) {
      toast.error('删除失败，请稍后重试')
      return
    }

    const successSet = new Set(successIds)
    const deletedUnreadCount = rawNotifications.value.filter(item => successSet.has(item.id) && item.is_read !== 1).length
    rawNotifications.value = rawNotifications.value.filter(item => !successSet.has(item.id))
    selectedIds.value = selectedIds.value.filter(id => !successSet.has(id))
    currentTotal.value = Math.max(0, currentTotal.value - successIds.length)
    if (currentDetail.value && successSet.has(currentDetail.value.id)) {
      detailVisible.value = false
      currentDetail.value = null
    }

    adjustTabTotal(activeTab.value, -successIds.length)
    adjustUnreadStats(activeTab.value, -deletedUnreadCount)
    emitUnreadCount()

    const totalPages = Math.max(1, Math.ceil(currentTotal.value / pageSize.value))
    if (pageNo.value > totalPages) {
      pageNo.value = totalPages
    }
    await loadData()

    if (failedCount > 0) {
      toast.warning(`已删除 ${successIds.length} 条，${failedCount} 条失败`)
    } else {
      toast.success(`已删除 ${successIds.length} 条通知`)
    }
  } finally {
    deleting.value = false
  }
}

const canOpenBiz = (item: NotificationItem) => Boolean(item.bizId && normalizeBizType(item.bizType).includes('article'))

const openBiz = (item: NotificationItem) => {
  if (!item.bizId) return
  detailVisible.value = false
  void router.push(`/web/articles/${item.bizId}`)
}

const emitUnreadCount = () => {
  const count = Object.values(tabStats.value).reduce((sum, item) => sum + Number(item.unread || 0), 0)
  window.dispatchEvent(new CustomEvent('notification-unread-change', { detail: { count } }))
}

const adjustUnreadStats = (category: TabKey, delta: number) => {
  const current = tabStats.value[category]
  if (!current) return
  tabStats.value = {
    ...tabStats.value,
    [category]: {
      total: current.total,
      unread: Math.max(0, current.unread + delta),
    },
  }
}

const adjustTabTotal = (category: TabKey, delta: number) => {
  const current = tabStats.value[category]
  if (!current) return
  tabStats.value = {
    ...tabStats.value,
    [category]: {
      total: Math.max(0, current.total + delta),
      unread: current.unread,
    },
  }
}

const toItem = (item: NotificationInfo): NotificationItem => {
  const bizType = normalizeBizType(item.biz_type)
  const category = resolveNotificationCategory(item)
  const isArticle = bizType.includes('article') || bizType.includes('audit')
  const isComment = category === 'reply'
  const isMention = category === 'mention'
  const isLike = category === 'like'
  const isTeam = bizType.includes('team')
  const tagType = item.is_read === 1
    ? 'info'
    : isLike
      ? 'danger'
      : isMention
        ? 'primary'
        : isComment
        ? 'warning'
        : 'success'
  const presentation = categoryPresentation(category)

  return {
    id: item.id,
    title: item.title,
    desc: item.content,
    publisher: isLike ? '互动通知' : isMention ? '提及通知' : isComment ? '评论通知' : isArticle ? '稿件系统' : isTeam ? '分队通知' : '平台通知',
    time: formatTime(item.gmt_create),
    rawTime: item.gmt_create || '',
    tag: typeLabels[bizType] || presentation.label,
    tagType,
    icon: presentation.icon,
    color: presentation.color,
    bg: presentation.bg,
    unread: item.is_read !== 1,
    category,
    bizType: item.biz_type || '',
    bizId: item.biz_id,
  }
}

const normalizeBizType = (value?: string) => (value || '').trim().toLowerCase()

const resolveNotificationCategory = (item: NotificationInfo | NotificationItem): TabKey => {
  const source = item as NotificationInfo & Partial<NotificationItem>
  const bizType = normalizeBizType(source.biz_type ?? source.bizType)
  if (bizType.includes('like') || bizType.includes('thumb')) return 'like'
  if (
    bizType.includes('mention')
    || bizType.includes('at_me')
    || source.title?.includes('@')
    || source.content?.includes('@')
  ) {
    return 'mention'
  }
  if (
    bizType.includes('reply')
    || bizType.includes('article_comment')
    || bizType === 'comment'
    || bizType === 'comment_reply'
  ) {
    return 'reply'
  }
  return 'system'
}

const categoryPresentation = (category: TabKey) => {
  const map: Record<TabKey, { label: string; icon: string; color: string; bg: string }> = {
    system: { label: '系统通知', icon: 'Bell', color: '#2ecc71', bg: '#e8f8ef' },
    reply: { label: '回复我的', icon: 'ChatDotRound', color: '#3498db', bg: '#ebf5fb' },
    mention: { label: '提到我的', icon: 'AtSign', color: '#8b5cf6', bg: '#f3e8ff' },
    like: { label: '收到的赞', icon: 'Heart', color: '#ef4444', bg: '#fef2f2' },
  }
  return map[category]
}

const importantItems = computed(() => importantItemsData.value)

const formatTime = (value?: string) => {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}

const getPageNumbers = () => {
  const totalPages = Math.max(1, Math.ceil(currentTotal.value / pageSize.value))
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

onMounted(() => {
  loadImportantIds()
  loadImportantData()
  void loadData()
})

watch(pageNo, (next, prev) => {
  if (next !== prev) {
    clearSelection()
    void loadData()
  }
})
</script>

<style scoped lang="scss">
.user-notifications {
  .notify-card {
    border: none;
    border-radius: 20px;
    padding: 10px;
  }

  .action-bar {
    display: flex;
    align-items: center;
  }

  .notify-group {
    .group-date {
      margin: 20px 0 10px;
      color: #909399;
      font-size: 13px;
    }
  }

  .notify-item {
    position: relative;
    display: flex;
    align-items: center;
    padding: 20px;
    border-radius: 12px;
    cursor: pointer;
    transition: background 0.3s;

    &.unread {
      background: #fbfdff;
    }

    &.selected,
    &:hover {
      background: #f8fafc;

      .arrow-right {
        opacity: 1;
        transform: translateX(0);
      }
    }

    .icon-wrap {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 44px;
      height: 44px;
      border-radius: 50%;
      flex: 0 0 auto;
    }

    .star-toggle {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 28px;
      height: 28px;
      margin-left: 10px;
      border: 0;
      border-radius: 999px;
      background: transparent;
      color: #c0c4cc;
      cursor: pointer;
      transition: color 0.2s, background 0.2s, transform 0.2s;

      &:hover,
      &.active {
        background: #fff7db;
        color: #f59e0b;
      }

      &.active {
        transform: scale(1.04);
      }
    }

    .content {
      flex: 1;
      min-width: 0;
      margin-left: 15px;

      .title-row {
        display: flex;
        align-items: center;
        min-width: 0;

        .title {
          overflow: hidden;
          color: #303133;
          font-size: 15px;
          font-weight: bold;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .unread-dot {
          width: 6px;
          height: 6px;
          margin-left: 10px;
          border-radius: 50%;
          background: #e74c3c;
          flex: 0 0 auto;
        }
      }

      .desc {
        display: -webkit-box;
        overflow: hidden;
        margin: 6px 0 10px;
        color: #606266;
        font-size: 13px;
        line-height: 1.5;
        -webkit-box-orient: vertical;
        -webkit-line-clamp: 2;
      }

      .meta {
        color: #909399;
        font-size: 12px;

        .publisher {
          margin-right: 20px;
        }
      }
    }

    .arrow-right {
      color: #c0c4cc;
      flex-shrink: 0;
      opacity: 0;
      transform: translateX(-10px);
      transition: all 0.3s;
    }
  }

  .pagination-wrap {
    display: flex;
    justify-content: flex-end;
    margin-top: 20px;
  }

  .side-section {
    border-radius: 20px;
    background: #fff;
    padding: 25px;

    h3 {
      margin: 0;
      font-size: 16px;
    }
  }

  .section-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .important-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    max-height: 500px;
    overflow-y: auto;
  }

  .important-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 12px;
    border-radius: 10px;
    background: #fefce8;
    cursor: pointer;
    transition: background 0.2s;

    &:hover {
      background: #fef9c3;
    }
  }

  .important-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    border-radius: 50%;
    flex-shrink: 0;
  }

  .important-content {
    flex: 1;
    min-width: 0;

    .important-title {
      overflow: hidden;
      color: #303133;
      font-size: 13px;
      font-weight: 500;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .important-time {
      color: #909399;
      font-size: 11px;
      margin-top: 2px;
    }
  }

  .important-unstar {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border: 0;
    border-radius: 999px;
    background: transparent;
    color: #f59e0b;
    cursor: pointer;
    flex-shrink: 0;
    transition: background 0.2s;

    &:hover {
      background: #fde68a;
    }
  }

  .detail-head {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 14px;
  }

  .detail-read,
  .detail-unread {
    color: #909399;
    font-size: 13px;
  }

  .detail-unread {
    color: #e74c3c;
  }

  .detail-content {
    color: #475569;
    font-size: 14px;
    line-height: 1.8;
    white-space: pre-wrap;
  }

  .detail-meta {
    display: flex;
    flex-direction: column;
    gap: 6px;
    margin-top: 20px;
    color: #909399;
    font-size: 12px;
  }

  .mt-20 { margin-top: 20px; }
  .mb-20 { margin-bottom: 20px; }
  .ml-15 { margin-left: 15px; }
  .ml-10 { margin-left: 10px; }
  .mr-15 { margin-right: 15px; }
}
</style>
