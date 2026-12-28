<template>
  <div class="announcement-list-page animate-fade-in-up">
    <p v-if="!readStateAvailable" role="status" class="mb-4 rounded-lg bg-amber-50 p-3 text-sm text-amber-900">公告阅读状态暂不可用，请稍后重试。当前仍可查看公告正文。</p>
    <div class="page-head">
      <div>
        <h2>平台公告</h2>
        <p>查看管理员发布的公告，并同步已读状态。</p>
      </div>
      <div class="head-actions">
        <el-input
          v-model="keyword"
          clearable
          class="search-input"
          placeholder="搜索公告标题、内容或发布者"
          @clear="resetPage"
          @keyup.enter="resetPage"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-switch :disabled="!readStateAvailable" v-model="unreadOnly" inline-prompt active-text="未读" inactive-text="全部" />
        <el-button
          type="primary"
          :loading="markingAll"
          :disabled="unreadCount === 0 || !readStateAvailable || loading || markingAll"
          @click="markAllRead"
        >
          全部已读
        </el-button>
      </div>
    </div>

    <div class="summary-row">
      <div class="summary-card">
        <span class="label">公告总数</span>
        <strong>{{ totalAnnouncements }}</strong>
      </div>
      <div class="summary-card">
        <span class="label">未读公告</span>
        <strong>{{ readStateAvailable ? unreadCount : '—' }}</strong>
      </div>
      <div class="summary-card">
        <span class="label">筛选结果</span>
        <strong>{{ total }}</strong>
      </div>
    </div>

    <el-card shadow="never" class="announcement-card">
      <div v-loading="loading">
        <el-empty v-if="announcements.length === 0" description="暂无符合条件的平台公告" />
        <div v-else class="announcement-list">
          <article
            v-for="item in announcements"
            :key="item.id"
            class="announcement-item"
            :class="{ unread: isAnnouncementRead(item.id) === false }"
            @click="openAnnouncement(item)"
          >
            <span
              class="left-marker"
              :style="{ backgroundColor: isAnnouncementRead(item.id) ? '#d1d5db' : primaryColor }"
            ></span>
            <div class="announcement-main">
              <div class="top-row">
                <div class="title-wrap">
                  <h3><button type="button" class="announcement-title-button" @click.stop="openAnnouncement(item)">{{ item.title }}</button></h3>
                  <el-tag size="small" effect="light" :type="isAnnouncementRead(item.id) ? 'info' : 'success'">
                    {{ readLabel(item.id) }}
                  </el-tag>
                  <el-tag v-if="item.submission_enabled" size="small" effect="light" type="warning">征稿中</el-tag>
                </div>
                <span class="time">{{ formatTime(item.publish_time || item.gmt_create) }}</span>
              </div>
              <p>{{ snippet(item.content) }}</p>
              <div class="meta">
                <span>{{ item.publisher_name || '平台管理员' }}</span>
                <span>ID {{ item.id }}</span>
              </div>
              <div v-if="isStudent" class="announcement-submission-actions">
                <button v-if="item.submission_enabled" type="button" class="announcement-submission-button primary" @click.stop="openSubmission(item, 'submit')">我要投稿</button>
                <button type="button" class="announcement-submission-button" @click.stop="openSubmission(item, 'mine')">我的投稿</button>
              </div>
            </div>
            <el-icon class="jump-icon"><ArrowRight /></el-icon>
          </article>
        </div>

        <div v-if="total > pageSize" class="pagination-wrap">
          <el-pagination
            v-model:current-page="pageNo"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50]"
            :total="total"
            background
            layout="total, sizes, prev, pager, next"
            @size-change="resetPage"
          />
        </div>
      </div>
    </el-card>

    <Teleport to="body">
      <div
        v-if="detailVisible && currentAnnouncement"
        class="announcement-modal"
        @click.self="closeAnnouncement"
      >
        <section
          class="announcement-modal-panel"
          role="dialog"
          aria-modal="true"
          aria-labelledby="announcement-modal-title"
        >
          <header class="announcement-modal-header">
            <div>
              <span
                class="announcement-status"
                :class="{ unread: isAnnouncementRead(currentAnnouncement.id) === false }"
              >
                {{ readLabel(currentAnnouncement.id) }}
              </span>
              <h2 id="announcement-modal-title">{{ currentAnnouncement.title }}</h2>
            </div>
            <button class="announcement-modal-close" type="button" aria-label="关闭公告详情" @click="closeAnnouncement">
              ×
            </button>
          </header>

          <div class="announcement-modal-body">
            <div class="announcement-modal-meta">
              <span>发布者：{{ currentAnnouncement.publisher_name || '平台管理员' }}</span>
              <span>{{ formatTime(currentAnnouncement.publish_time || currentAnnouncement.gmt_create) }}</span>
            </div>
            <div v-if="readSyncError && readSyncErrorId === currentAnnouncement.id" class="read-sync-error" role="status">
              <span>{{ readSyncError }}</span>
              <button type="button" :disabled="readSyncing" @click="retryAnnouncementRead(currentAnnouncement)">{{ readSyncing ? '正在同步...' : '重试' }}</button>
            </div>
            <div v-else-if="readSyncingIds.includes(currentAnnouncement.id)" class="read-sync-pending" role="status">正在同步公告已读状态...</div>
            <article class="announcement-modal-content">{{ currentAnnouncement.content }}</article>
            <section v-if="currentAnnouncement.submission_requirements" class="announcement-submission-requirements">
              <h3>投稿格式要求</h3>
              <p>{{ currentAnnouncement.submission_requirements }}</p>
            </section>
            <div v-if="isStudent" class="announcement-submission-actions">
              <button v-if="currentAnnouncement.submission_enabled" type="button" class="announcement-submission-button primary" @click="openSubmission(currentAnnouncement, 'submit')">我要投稿</button>
              <button type="button" class="announcement-submission-button" @click="openSubmission(currentAnnouncement, 'mine')">我的投稿</button>
            </div>
          </div>
        </section>
      </div>
    </Teleport>
    <AnnouncementSubmissionDialog v-model:open="submissionVisible" :announcement-id="submissionAnnouncementId" :initial-tab="submissionInitialTab" />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { ElButton, ElCard, ElEmpty, ElIcon, ElInput, ElLoadingDirective as vLoading, ElMessage, ElPagination, ElSwitch, ElTag } from 'element-plus'
import 'element-plus/es/components/button/style/css'
import 'element-plus/es/components/card/style/css'
import 'element-plus/es/components/empty/style/css'
import 'element-plus/es/components/icon/style/css'
import 'element-plus/es/components/input/style/css'
import 'element-plus/es/components/loading/style/css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/pagination/style/css'
import 'element-plus/es/components/switch/style/css'
import 'element-plus/es/components/tag/style/css'
import { ArrowRight, Search } from '@element-plus/icons-vue'
import { useThemeStore } from '@/store/theme'
import { useUserStore } from '@/store/user'
import AnnouncementSubmissionDialog from '@/components/announcements/AnnouncementSubmissionDialog.vue'
import {
  userContentApi,
  type PlatformAnnouncementInfo,
} from '@/api/content'

const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isStudent = computed(() => Boolean(userStore.identity && ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN'].includes(userStore.identity.role_code)))
const submissionVisible = ref(false)
const submissionAnnouncementId = ref<number | null>(null)
const submissionInitialTab = ref<'submit' | 'mine'>('submit')

const loading = ref(false)
const markingAll = ref(false)
const keyword = ref('')
const unreadOnly = ref(false)
const pageNo = ref(1)
const pageSize = ref(10)
const announcements = ref<PlatformAnnouncementInfo[]>([])
const total = ref(0)
const totalAnnouncements = ref(0)
const totalUnread = ref(0)
const readStateAvailable = computed(() => announcements.value.every(item => typeof item.is_read === 'boolean'))
let announcementRequest = 0
const detailVisible = ref(false)
const currentAnnouncement = ref<PlatformAnnouncementInfo | null>(null)
const readSyncError = ref('')
const readSyncErrorId = ref<number | null>(null)
const readSyncing = ref(false)
const readSyncingIds = ref<number[]>([])

const unreadCount = computed(() => totalUnread.value)

const emitAnnouncementUnreadCount = () => {
  window.dispatchEvent(new CustomEvent('platform-announcement-unread-change', { detail: { count: unreadCount.value } }))
}

const resetPage = () => {
  pageNo.value = 1
}

const formatTime = (value?: string) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

const snippet = (value?: string | null) => {
  const plainText = (value || '').replace(/<[^>]*>?/gm, '').replace(/&nbsp;/g, ' ')
  const text = plainText.replace(/\s+/g, ' ').trim()
  return text.length > 96 ? `${text.slice(0, 96)}...` : text || '暂无公告内容'
}

const loadAnnouncements = async () => {
  const request = ++announcementRequest
  loading.value = true
  try {
    const searchKeyword = keyword.value.trim()
    const result = await userContentApi.platformAnnouncements({
      page_no: pageNo.value,
      page_size: pageSize.value,
      keyword: searchKeyword || undefined,
      unread_only: unreadOnly.value || undefined,
    })
    if (request !== announcementRequest) return
    announcements.value = result.items || []
    total.value = Number(result.total || 0)
  } catch (error) {
    if (request !== announcementRequest) return
    announcements.value = []
    total.value = 0
    ElMessage.error(error instanceof Error ? error.message : '平台公告加载失败')
  } finally {
    if (request === announcementRequest) loading.value = false
  }
}

const loadAnnouncementStats = async () => {
  const [allResult, unreadResult] = await Promise.all([
    userContentApi.platformAnnouncements({ page_no: 1, page_size: 1 }),
    userContentApi.platformAnnouncements({
      page_no: 1,
      page_size: 1,
      unread_only: true,
    }),
  ])
  totalAnnouncements.value = Number(allResult.total || 0)
  totalUnread.value = Number(unreadResult.total || 0)
}

const reload = async () => {
  try {
    await Promise.all([loadAnnouncements(), loadAnnouncementStats()])
    emitAnnouncementUnreadCount()
    openRouteAnnouncement()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '公告数据刷新失败')
  }
}

const isAnnouncementRead = (id: number) => {
  const item = announcements.value.find(item => item.id === id) || (currentAnnouncement.value?.id === id ? currentAnnouncement.value : null)
  return typeof item?.is_read === 'boolean' ? item.is_read : null
}
const readLabel = (id: number) => isAnnouncementRead(id) === null ? '状态待同步' : isAnnouncementRead(id) ? '已读' : '未读'

const markAnnouncementRead = async (id: number) => {
  if (!id || isAnnouncementRead(id) !== false || readSyncingIds.value.includes(id)) return
  readSyncingIds.value = [...readSyncingIds.value, id]
  readSyncing.value = true
  if (currentAnnouncement.value?.id === id) {
    readSyncError.value = ''
    readSyncErrorId.value = null
  }
  try {
    await userContentApi.markPlatformAnnouncementRead(id)
    for (const item of announcements.value) if (item.id === id) item.is_read = true
    if (currentAnnouncement.value?.id === id) currentAnnouncement.value.is_read = true
    totalUnread.value = Math.max(0, totalUnread.value - 1)
    if (unreadOnly.value) await loadAnnouncements()
    emitAnnouncementUnreadCount()
  } catch (error) {
    emitAnnouncementUnreadCount()
    if (currentAnnouncement.value?.id === id) {
      readSyncErrorId.value = id
      readSyncError.value = error instanceof Error ? `公告内容已打开，但已读状态同步失败：${error.message}` : '公告内容已打开，但已读状态同步失败。'
    }
    throw error
  } finally {
    readSyncingIds.value = readSyncingIds.value.filter(pendingId => pendingId !== id)
    readSyncing.value = readSyncingIds.value.length > 0
  }
}

const openAnnouncement = async (announcement: PlatformAnnouncementInfo) => {
  currentAnnouncement.value = announcement
  readSyncError.value = ''
  readSyncErrorId.value = null
  detailVisible.value = true
  try {
    await markAnnouncementRead(announcement.id)
  } catch {
    // The announcement detail stays available while read status can be retried in place.
  }
}

const retryAnnouncementRead = async (announcement: PlatformAnnouncementInfo) => {
  try {
    await markAnnouncementRead(announcement.id)
  } catch {
    // Keep the inline retry state and the already opened announcement visible.
  }
}

const closeAnnouncement = () => {
  detailVisible.value = false
  currentAnnouncement.value = null
  readSyncError.value = ''
  readSyncErrorId.value = null
}

const openSubmission = async (announcement: PlatformAnnouncementInfo, tab: 'submit' | 'mine') => {
  if (!isStudent.value) return
  closeAnnouncement()
  submissionAnnouncementId.value = announcement.id
  submissionInitialTab.value = tab
  await nextTick()
  submissionVisible.value = true
}

const handleAnnouncementKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Escape' && detailVisible.value) {
    closeAnnouncement()
  }
}

const openRouteAnnouncement = () => {
  const id = Number(route.query.announcement_id)
  if (!Number.isFinite(id) || id <= 0) return
  const target = announcements.value.find(item => item.id === id)
  if (target) {
    void openAnnouncement(target)
    void router.replace({ path: route.path, query: { ...route.query, announcement_id: undefined } })
  }
}

const collectUnreadAnnouncementIds = async () => {
  const ids: number[] = []
  const requestPageSize = 100
  let current = 1
  let totalPages = 1

  while (current <= totalPages) {
    const result = await userContentApi.platformAnnouncements({
      page_no: current,
      page_size: requestPageSize,
      unread_only: true,
    })
    const items = result.items || []
    ids.push(...items.map(item => item.id).filter(id => Number.isFinite(id) && id > 0))
    totalPages = Math.max(1, Math.ceil(Number(result.total || 0) / requestPageSize))
    current += 1
  }

  return Array.from(new Set(ids))
}

const markAllRead = async () => {
  markingAll.value = true
  try {
    const unreadIds = await collectUnreadAnnouncementIds()
    if (unreadIds.length === 0) {
      totalUnread.value = 0
      emitAnnouncementUnreadCount()
      ElMessage.success('平台公告已全部标记为已读')
      return
    }
    const results = await Promise.allSettled(unreadIds.map(id => userContentApi.markPlatformAnnouncementRead(id)))
    await Promise.all([loadAnnouncements(), loadAnnouncementStats()])
    emitAnnouncementUnreadCount()
    if (results.some(result => result.status === 'rejected')) {
      ElMessage.error('部分公告未能标记已读，已刷新状态，请重试')
      return
    }
    ElMessage.success('平台公告已全部标记为已读')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '全部标记已读失败')
  } finally {
    markingAll.value = false
  }
}

watch([keyword, unreadOnly], async () => {
  if (pageNo.value !== 1) {
    pageNo.value = 1
    return
  }
  await Promise.all([loadAnnouncements(), loadAnnouncementStats()])
  emitAnnouncementUnreadCount()
  openRouteAnnouncement()
})

watch([pageNo, pageSize], async () => {
  await loadAnnouncements()
  openRouteAnnouncement()
})

watch(detailVisible, (visible) => {
  document.body.classList.toggle('announcement-modal-open', visible)
})

onMounted(() => {
  window.addEventListener('keydown', handleAnnouncementKeydown)
  void reload()
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleAnnouncementKeydown)
  document.body.classList.remove('announcement-modal-open')
})
</script>

<style scoped lang="scss">
.announcement-list-page {
  color: #111827;

  .page-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    margin-bottom: 24px;
    padding: 26px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.14);
    border-radius: 16px;
    background: linear-gradient(135deg, var(--primary-color-light), #fff);

    h2 {
      margin: 0;
      font-size: 28px;
      font-weight: 700;
    }

    p {
      margin: 8px 0 0;
      color: #6b7280;
      font-size: 14px;
    }
  }

  .head-actions {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .search-input {
    width: 300px;
  }

  .summary-row {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
    margin-bottom: 22px;
  }

  .summary-card {
    padding: 18px 20px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 10px;
    background: #fff;

    .label {
      display: block;
      color: #6b7280;
      font-size: 13px;
    }

    strong {
      display: block;
      margin-top: 10px;
      font-size: 28px;
      line-height: 1;
    }
  }

  .announcement-card {
    border-radius: 12px;
  }

  .announcement-list {
    display: flex;
    flex-direction: column;
    gap: 14px;
  }

  .announcement-item {
    display: flex;
    align-items: stretch;
    gap: 16px;
    padding: 18px 20px;
    border: 1px solid #e5e7eb;
    border-radius: 10px;
    background: #fff;
    cursor: pointer;
    transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;

    &:hover {
      border-color: rgba(var(--primary-color-rgb), 0.38);
      box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
      transform: translateY(-1px);
    }

    &.unread {
      background: linear-gradient(135deg, rgba(var(--primary-color-rgb), 0.06), #fff 58%);
    }
  }

  .left-marker {
    width: 4px;
    border-radius: 999px;
    flex-shrink: 0;
  }

  .announcement-main {
    min-width: 0;
    flex: 1;
  }

  .top-row,
  .title-wrap,
  .meta {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .top-row {
    justify-content: space-between;
    margin-bottom: 10px;
  }

  .title-wrap {
    min-width: 0;
  }

  h3 {
    margin: 0;
    overflow: hidden;
    font-size: 18px;
    font-weight: 700;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .announcement-title-button { max-width: 100%; overflow: hidden; text-align: left; text-overflow: ellipsis; vertical-align: bottom; }
  .announcement-title-button:focus-visible { outline: 2px solid var(--primary-color); outline-offset: 2px; border-radius: 3px; }

  p {
    margin: 0;
    color: #374151;
    line-height: 1.7;
  }

  .time,
  .meta,
  .detail-head,
  .detail-meta {
    color: #6b7280;
    font-size: 13px;
  }

  .meta {
    justify-content: space-between;
    margin-top: 12px;
  }

  .jump-icon {
    align-self: center;
    color: var(--primary-color);
  }

  .pagination-wrap {
    display: flex;
    justify-content: flex-end;
    margin-top: 22px;
  }

  .detail-head {
    display: flex;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
  }

  .detail-content {
    margin-top: 20px;
    color: #1f2937;
    line-height: 1.8;
  }

  .ueditor-content {
    :deep(img) {
      max-width: 100%;
      height: auto;
      border-radius: 8px;
      margin: 10px 0;
    }
    :deep(p) {
      margin: 0.5em 0;
    }
  }
}
</style>

<style lang="scss">
.announcement-submission-actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 16px; }
.announcement-submission-button { min-height: 36px; padding: 7px 15px; border: 1px solid #d1d5db; border-radius: 7px; background: #fff; color: #374151; font-size: 13px; font-weight: 600; cursor: pointer; }
.announcement-submission-button.primary { border-color: var(--primary-color); background: var(--primary-color); color: #fff; }
.announcement-submission-button:focus-visible { outline: 2px solid var(--primary-color); outline-offset: 3px; }
.announcement-submission-requirements { margin-top: 24px; padding: 16px; border: 1px solid #dbeafe; border-radius: 8px; background: #f8fbff; }
.announcement-submission-requirements h3 { margin: 0 0 8px; font-size: 15px; font-weight: 600; }
.announcement-submission-requirements p { margin: 0; white-space: pre-wrap; overflow-wrap: anywhere; color: #374151; line-height: 1.8; font-size: 14px; }
body.announcement-modal-open {
  overflow: hidden;
}

.announcement-modal {
  position: fixed;
  inset: 0;
  z-index: 3000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
  background: rgba(15, 23, 42, 0.48);
  backdrop-filter: blur(2px);
}

.announcement-modal-panel {
  position: relative;
  width: min(760px, calc(100vw - 48px));
  max-height: min(78vh, 760px);
  overflow: hidden;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.26);
}

.announcement-modal-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding: 22px 56px 18px 24px;
  border-bottom: 1px solid #eef2f7;

  h2 {
    margin: 10px 0 0;
    color: #111827;
    font-size: 24px;
    line-height: 1.35;
    word-break: break-word;
  }
}

.announcement-status {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #6b7280;
  font-size: 12px;
  font-weight: 600;

  &.unread {
    background: rgba(34, 197, 94, 0.14);
    color: #16a34a;
  }
}

.announcement-modal-close {
  position: absolute;
  top: 16px;
  right: 16px;
  width: 34px;
  height: 34px;
  border: 1px solid #e5e7eb;
  border-radius: 50%;
  background: #fff;
  color: #6b7280;
  cursor: pointer;
  font-size: 22px;
  line-height: 30px;
  transition: color 0.2s ease, border-color 0.2s ease, background 0.2s ease;

  &:hover {
    border-color: rgba(var(--primary-color-rgb), 0.34);
    background: var(--primary-color-light);
    color: var(--primary-color);
  }
}

.announcement-modal-body {
  max-height: calc(min(78vh, 760px) - 92px);
  overflow-y: auto;
  padding: 22px 24px 26px;
}

.announcement-modal-meta {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 20px;
  color: #6b7280;
  font-size: 13px;
}

.announcement-modal-content {
  color: #1f2937;
  font-size: 15px;
  line-height: 1.85;
  word-break: break-word;

  img {
    display: block;
    max-width: 100%;
    height: auto;
    margin: 14px 0;
    border-radius: 8px;
  }

  .read-sync-error,
  .read-sync-pending {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 16px;
    padding: 10px 12px;
    border-radius: 8px;
    background: #fff7ed;
    color: #9a3412;
    font-size: 13px;
  }

  .read-sync-error button {
    flex: 0 0 auto;
    border: 1px solid currentColor;
    border-radius: 6px;
    padding: 5px 10px;
    font-weight: 600;
  }

  .read-sync-error button:disabled { opacity: .55; cursor: wait; }

  p {
    margin: 0.65em 0;
  }
}

@media (max-width: 768px) {
  .announcement-modal {
    padding: 16px;
  }

  .announcement-modal-panel {
    width: calc(100vw - 32px);
    max-height: 82vh;
  }

  .announcement-modal-header {
    padding: 18px 52px 16px 18px;

    h2 {
      font-size: 20px;
    }
  }

  .announcement-modal-body {
    max-height: calc(82vh - 88px);
    padding: 18px;
  }

  .announcement-modal-meta {
    flex-direction: column;
    gap: 6px;
  }
}
</style>
