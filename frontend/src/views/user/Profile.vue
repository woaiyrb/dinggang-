<template>
  <div class="user-profile">
    <section class="profile-hero">
      <div class="profile-identity">
        <Avatar shape="circle" class="profile-avatar">
          <AvatarImage :src="avatarUrl" />
          <AvatarFallback>{{ avatarFallback }}</AvatarFallback>
        </Avatar>
        <div class="identity-main">
          <div class="title-row">
            <h2>{{ displayName }}</h2>
            <Badge variant="secondary" class="role-badge">{{ profile.role_name || '用户' }}</Badge>
          </div>
          <div class="identity-meta">
            <span><MapPin class="size-3.5" />{{ profile.team_name || (profile.team_id === null ? '未绑定分队' : '—') }}</span>
            <span>
              <UserRound class="size-3.5" />
              {{ profile.username || '-' }}
              <Badge v-if="profile.wechat_bound" variant="secondary" class="wechat-badge bound">微信已绑定</Badge>
              <Badge v-else-if="profile.wechat_bound === false" variant="outline" class="wechat-badge">微信未绑定</Badge>
            </span>
          </div>
        </div>
      </div>
      <Button type="button" variant="outline" @click="openProfileEditor">编辑资料</Button>
    </section>

    <section v-if="editorOpen" class="profile-edit-panel" aria-label="编辑个人资料">
      <div class="section-head compact"><div><h3>编辑个人资料</h3><p>头像和手机号会同步到你的个人账号。</p></div></div>
      <form class="profile-edit-form" @submit.prevent="saveProfile">
        <div class="avatar-edit-row">
          <Avatar class="profile-avatar"><AvatarImage :src="draftAvatarUrl || avatarUrl" /><AvatarFallback>{{ avatarFallback }}</AvatarFallback></Avatar>
          <div>
            <input ref="avatarFileInput" class="sr-only" type="file" accept="image/jpeg,image/png,image/gif,image/webp" @change="uploadAvatar" />
            <Button type="button" variant="outline" :disabled="uploadingAvatar || savingProfile" @click="avatarFileInput?.click()">{{ uploadingAvatar ? '正在上传...' : '更换头像' }}</Button>
            <p class="edit-hint">支持 JPG、PNG、GIF、WebP，文件不超过 5 MB。</p>
          </div>
        </div>
        <label class="edit-field"><span>手机号</span><input v-model="draftPhone" type="tel" maxlength="20" autocomplete="tel" placeholder="选填" /></label>
        <p v-if="profileEditError" class="edit-error" role="alert">{{ profileEditError }}</p>
        <div class="edit-actions">
          <Button type="button" variant="outline" :disabled="uploadingAvatar || savingProfile" @click="editorOpen = false">取消</Button>
          <Button type="submit" :disabled="uploadingAvatar || savingProfile">{{ savingProfile ? '正在保存...' : '保存资料' }}</Button>
        </div>
      </form>
    </section>

    <section class="shortcut-panel">
      <div class="section-head">
        <div>
          <h3>个人中心</h3>
          <p>保留你的收藏、点赞和浏览足迹。</p>
        </div>
        <Button variant="outline" class="refresh-button" :disabled="loading" @click="loadProfileData">
          <Loader2 v-if="loading" class="size-4 animate-spin" />
          <RefreshCw v-else class="size-4" />
          刷新
        </Button>
      </div>

      <p v-if="loadFailures.length" role="alert" class="mb-3 text-sm text-destructive">
        {{ loadFailures.join('、') }}加载失败，请点击刷新重试。
      </p>
      <div class="shortcut-grid">
        <button
          v-for="item in shortcuts"
          :key="item.key"
          class="shortcut-card"
          type="button"
          @click="router.push(item.path)"
        >
          <span class="icon-shell" :style="{ color: item.color, background: item.bg }">
            <component :is="item.icon" class="size-6" />
          </span>
          <span class="shortcut-copy">
            <strong>{{ item.title }}</strong>
            <small>{{ item.desc }}</small>
          </span>
          <span class="shortcut-count">{{ item.count ?? '—' }}</span>
          <ChevronRight class="shortcut-arrow size-5" />
        </button>
      </div>
    </section>

    <section class="recent-panel">
      <div class="section-head compact">
        <div>
          <h3>最近记录</h3>
          <p>按收藏、点赞和浏览的操作时间排列。</p>
        </div>
      </div>

      <div v-if="loading" class="loading-state">
        <Loader2 class="size-5 animate-spin" />
        <span>加载中...</span>
      </div>

      <div v-else-if="recentItems.length" class="recent-table">
        <table>
          <thead>
            <tr>
              <th>稿件信息</th>
              <th>来源</th>
              <th>分队 / 作者</th>
              <th>操作时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in recentItems" :key="`${item.source}-${item.article.id}`" @click="openArticle(item.article.id)">
              <td>
                <div class="article-cell">
                  <img v-if="item.article.cover_url" :src="item.article.cover_url" alt="" />
                  <span v-else class="cover-fallback">{{ item.article.title?.slice(0, 1) || '—' }}</span>
                  <div>
                    <strong>{{ item.article.title }}</strong>
                    <p>{{ summaryText(item.article) }}</p>
                  </div>
                </div>
              </td>
              <td>
                <span class="source-chip" :class="item.source">{{ item.sourceLabel }}</span>
              </td>
              <td>
                <div class="team-author">
                  <span>{{ item.article.team_name || '未知分队' }}</span>
                  <small>{{ item.article.author_name || '未知作者' }}</small>
                </div>
              </td>
              <td>{{ formatTime(item.time) }}</td>
              <td>
                <Button variant="outline" size="icon" class="row-button" title="查看" @click.stop="openArticle(item.article.id)">
                  <Eye class="size-4" />
                </Button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else class="empty-state">
        <Inbox class="size-12" />
        <p>{{ loadFailures.length ? '部分记录未能加载，请重试' : '暂无收藏、点赞或浏览记录' }}</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, ref, type Component } from 'vue'
import { useRouter } from 'vue-router'
import {
  Bookmark,
  ChevronRight,
  Eye,
  Heart,
  History,
  Inbox,
  Loader2,
  MapPin,
  RefreshCw,
  UserRound,
} from 'lucide-vue-next'
import { useUserStore } from '@/store/user'
import { userAuthApi, type AuthUserInfo } from '@/api/auth'
import { userContentApi, type ArticleInfo } from '@/api/content'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { toast } from 'vue-sonner'

type ShortcutKey = 'favorites' | 'likes' | 'history'
type RecentSource = ShortcutKey

interface RecentItem {
  source: RecentSource
  sourceLabel: string
  article: ArticleInfo
  time?: string | null
}

const router = useRouter()
const userStore = useUserStore()

const profile = ref<Partial<AuthUserInfo>>(userStore.identity || {})
const loading = ref(false)
const editorOpen = ref(false)
const avatarFileInput = ref<HTMLInputElement | null>(null)
const draftAvatarUrl = ref('')
const draftPhone = ref('')
const uploadingAvatar = ref(false)
const savingProfile = ref(false)
const profileEditError = ref('')
const counts = ref<Record<ShortcutKey, number | null>>({ favorites: null, likes: null, history: null })
const loadFailures = ref<string[]>([])
const recentBySource = ref<Record<RecentSource, ArticleInfo[]>>({
  favorites: [],
  likes: [],
  history: [],
})

const displayName = computed(() => profile.value.nickname || profile.value.username || '—')
const avatarUrl = computed(() => profile.value.avatar_url || '')
const avatarFallback = computed(() => displayName.value.slice(0, 1).toUpperCase())

const openProfileEditor = () => {
  draftAvatarUrl.value = profile.value.avatar_url || ''
  draftPhone.value = profile.value.phone || ''
  profileEditError.value = ''
  editorOpen.value = true
}

const uploadAvatar = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)) {
    profileEditError.value = '请选择 JPG、PNG、GIF 或 WebP 图片。'
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    profileEditError.value = '头像文件不能超过 5 MB。'
    return
  }
  uploadingAvatar.value = true
  profileEditError.value = ''
  try {
    const form = new FormData()
    form.append('file', file)
    const result = await userAuthApi.uploadAttachment(form)
    if (!result?.url) throw new Error('头像上传成功，但未收到图片地址。')
    draftAvatarUrl.value = result.url
  } catch (error) {
    profileEditError.value = error instanceof Error ? error.message : '头像上传失败，请重试。'
  } finally {
    uploadingAvatar.value = false
  }
}

const saveProfile = async () => {
  if (uploadingAvatar.value || savingProfile.value) return
  savingProfile.value = true
  profileEditError.value = ''
  try {
    await userAuthApi.updateProfile({ avatar_url: draftAvatarUrl.value || null, phone: draftPhone.value.trim() || null })
    const user = await userAuthApi.me()
    profile.value = user
    userStore.setIdentity(user)
    editorOpen.value = false
    toast.success('个人资料已更新')
  } catch (error) {
    profileEditError.value = error instanceof Error ? error.message : '保存个人资料失败，请重试。'
  } finally {
    savingProfile.value = false
  }
}

const shortcuts = computed<Array<{
  key: ShortcutKey
  title: string
  desc: string
  path: string
  count: number | null
  icon: Component
  color: string
  bg: string
}>>(() => [
  {
    key: 'favorites',
    title: '我的收藏',
    desc: '查看收藏过的已发布稿件',
    path: '/web/favorites',
    count: counts.value.favorites,
    icon: markRaw(Bookmark),
    color: '#7c3aed',
    bg: '#f3ecff',
  },
  {
    key: 'likes',
    title: '我的点赞',
    desc: '回看点赞过的内容',
    path: '/web/likes',
    count: counts.value.likes,
    icon: markRaw(Heart),
    color: '#e11d48',
    bg: '#fff1f2',
  },
  {
    key: 'history',
    title: '浏览历史',
    desc: '继续阅读最近访问的稿件',
    path: '/web/history',
    count: counts.value.history,
    icon: markRaw(History),
    color: '#0284c7',
    bg: '#eaf6ff',
  },
])

const recentItems = computed<RecentItem[]>(() => {
  const sourceMeta: Record<RecentSource, string> = {
    favorites: '我的收藏',
    likes: '我的点赞',
    history: '浏览历史',
  }
  const sortedItems = (Object.keys(recentBySource.value) as RecentSource[])
    .flatMap(source => recentBySource.value[source].map(article => ({
      source,
      sourceLabel: sourceMeta[source],
      article,
      time: article.action_time || article.actionTime,
    })))
    .sort((a, b) => String(b.time || '').localeCompare(String(a.time || '')))

  const seenArticleIds = new Set<number>()
  return sortedItems
    .filter(item => {
      if (seenArticleIds.has(item.article.id)) return false
      seenArticleIds.add(item.article.id)
      return true
    })
    .slice(0, 5)
})

const queryMap = {
  favorites: userContentApi.favorites,
  likes: userContentApi.likes,
  history: userContentApi.history,
}

const loadProfileData = async () => {
  loading.value = true
  loadFailures.value = []
  const keys = Object.keys(queryMap) as ShortcutKey[]
  const labels = { favorites: '收藏', likes: '点赞', history: '浏览历史' }
  try {
    await Promise.all([
      userAuthApi.me().then(user => {
        profile.value = user
        userStore.setIdentity(user)
      }).catch(() => loadFailures.value.push('个人资料')),
      ...keys.map(async key => {
        try {
          const page = await queryMap[key]({ page_no: 1, page_size: 5 })
          counts.value[key] = page.total ?? null
          recentBySource.value[key] = page.items ?? []
        } catch {
          counts.value[key] = null
          recentBySource.value[key] = []
          loadFailures.value.push(labels[key])
        }
      }),
    ])
  } finally {
    loading.value = false
  }
}

const openArticle = (id: number) => {
  void router.push(`/web/articles/${id}`)
}

const summaryText = (article: ArticleInfo) => {
  const raw = article.summary || article.content || ''
  return raw.replace(/<[^>]*>/g, '').slice(0, 80) || '暂无摘要'
}

const formatTime = (value?: string | null) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 10)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

onMounted(loadProfileData)
</script>

<style scoped lang="scss">
.user-profile {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.profile-hero,
.profile-edit-panel,
.shortcut-panel,
.recent-panel {
  border: 1px solid #eef2f4;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.03);
}

.profile-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  min-height: 168px;
  padding: 30px 34px;
  background: linear-gradient(112deg, #f7fffb 0%, #ffffff 58%, #f8fbff 100%);

  .profile-identity {
    display: flex;
    align-items: center;
    gap: 24px;
    min-width: 0;
  }

  .profile-avatar {
    width: 96px;
    height: 96px;
    border: 4px solid #fff;
    box-shadow: 0 12px 24px rgba(15, 23, 42, 0.08);
  }

  .identity-main {
    min-width: 0;

    .title-row {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 12px;
    }

    h2 {
      margin: 0;
      color: #111827;
      font-size: 28px;
      line-height: 1.2;
      font-weight: 800;
    }

    p {
      margin: 10px 0 0;
      color: #34495e;
      font-size: 15px;
    }
  }

  .role-badge {
    border-radius: 999px;
  }

  .wechat-badge {
    margin-left: 6px;
    font-size: 11px;
    padding: 0 6px;
    height: 20px;
    font-weight: normal;
    &.bound {
      background: #eef8f1;
      color: #10b981;
    }
  }

  .identity-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
    margin-top: 16px;
    color: #64748b;
    font-size: 13px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 6px;
    }
  }
}

.profile-edit-panel { padding: 26px 34px; }
.profile-edit-form { display: grid; gap: 20px; max-width: 520px; }
.avatar-edit-row { display: flex; align-items: center; gap: 22px; }
.edit-hint { margin: 8px 0 0; color: #64748b; font-size: 12px; }
.edit-field { display: grid; gap: 8px; color: #334155; font-weight: 600; }
.edit-field input { width: 100%; border: 1px solid #cbd5e1; border-radius: 8px; padding: 10px 12px; font-weight: 400; }
.edit-field input:focus { outline: 2px solid var(--primary-color); outline-offset: 1px; }
.edit-error { margin: 0; color: #b91c1c; }
.edit-actions { display: flex; justify-content: flex-end; gap: 10px; }

.shortcut-panel,
.recent-panel {
  padding: 24px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 20px;

  h3 {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 13px;
  }

  &.compact {
    margin-bottom: 14px;
  }
}

.refresh-button {
  height: 38px;
  gap: 7px;
}

.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.shortcut-card {
  position: relative;
  display: grid;
  grid-template-columns: 54px minmax(0, 1fr) auto 22px;
  align-items: center;
  gap: 14px;
  min-height: 106px;
  padding: 18px;
  border: 1px solid #eef2f4;
  border-radius: 10px;
  background: #fbfcfd;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s, transform 0.2s;

  &:hover {
    border-color: rgba(var(--primary-color-rgb), 0.35);
    box-shadow: 0 12px 24px rgba(15, 23, 42, 0.06);
    transform: translateY(-2px);
  }

  .icon-shell {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 54px;
    height: 54px;
    border-radius: 50%;
  }

  .shortcut-copy {
    min-width: 0;

    strong,
    small {
      display: block;
    }

    strong {
      color: #111827;
      font-size: 16px;
      line-height: 1.3;
    }

    small {
      margin-top: 7px;
      color: #64748b;
      font-size: 12px;
      line-height: 1.45;
    }
  }

  .shortcut-count {
    color: #111827;
    font-size: 28px;
    line-height: 1;
    font-weight: 800;
  }

  .shortcut-arrow {
    color: #94a3b8;
  }
}

.loading-state,
.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 180px;
  color: #94a3b8;
  font-size: 14px;
}

.empty-state {
  flex-direction: column;
}

.recent-table {
  overflow: hidden;
  border: 1px solid #eef2f4;
  border-radius: 10px;

  table {
    width: 100%;
    border-collapse: collapse;
    color: #475569;
    font-size: 14px;
  }

  thead {
    background: #fbfcfd;
    color: #111827;
    font-weight: 700;
  }

  th,
  td {
    padding: 14px 16px;
    border-bottom: 1px solid #eef2f4;
    text-align: center;
    vertical-align: middle;
  }

  th:first-child,
  td:first-child {
    width: 44%;
    text-align: left;
  }

  tbody tr {
    cursor: pointer;
    transition: background 0.2s;

    &:hover {
      background: #f9fafb;
    }

    &:last-child td {
      border-bottom: 0;
    }
  }
}

.article-cell {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;

  img,
  .cover-fallback {
    width: 86px;
    height: 58px;
    flex: 0 0 auto;
    border-radius: 8px;
  }

  img {
    object-fit: cover;
  }

  .cover-fallback {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    background: #eef8f1;
    color: var(--primary-color);
    font-size: 22px;
    font-weight: 800;
  }

  strong {
    display: block;
    overflow: hidden;
    color: #111827;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  p {
    display: -webkit-box;
    overflow: hidden;
    margin: 7px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.45;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 1;
  }
}

.team-author {
  display: flex;
  flex-direction: column;
  gap: 5px;

  span {
    color: #334155;
    font-weight: 600;
  }

  small {
    color: #94a3b8;
  }
}

.source-chip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 72px;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;

  &.favorites {
    background: #f3ecff;
    color: #7c3aed;
  }

  &.likes {
    background: #fff1f2;
    color: #e11d48;
  }

  &.history {
    background: #eaf6ff;
    color: #0284c7;
  }
}

.row-button {
  width: 32px;
  height: 32px;
  border-radius: 999px;
  border-color: var(--primary-color);
  color: var(--primary-color);

  &:hover {
    background: var(--primary-color);
    color: #fff;
  }
}

@media (max-width: 1024px) {
  .shortcut-grid {
    grid-template-columns: 1fr;
  }

  .recent-table {
    overflow-x: auto;

    table {
      min-width: 820px;
    }
  }
}

@media (max-width: 720px) {
  .profile-hero {
    align-items: flex-start;
    flex-direction: column;
    padding: 24px;

    .profile-identity {
      align-items: flex-start;
      flex-direction: column;
    }

    .profile-avatar {
      width: 82px;
      height: 82px;
    }
  }

  .section-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .shortcut-card {
    grid-template-columns: 48px minmax(0, 1fr) auto;

    .icon-shell {
      width: 48px;
      height: 48px;
    }

    .shortcut-arrow {
      display: none;
    }
  }
}
</style>
