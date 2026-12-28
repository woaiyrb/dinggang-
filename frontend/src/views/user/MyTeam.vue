<template>
  <div class="user-my-team animate-fade-in-up">
    <Card class="team-header-card shadow-none">
      <div class="team-banner-mask" :style="bannerStyle"></div>
      <div class="team-header-content">
        <div class="team-avatar-wrap">
          <Avatar size="lg">
            <AvatarImage :src="teamCover || ''" />
            <AvatarFallback>{{ teamName.slice(0, 1) }}</AvatarFallback>
          </Avatar>
          <button
            v-if="canManageTeamAvatar && !routeTeamId"
            type="button"
            class="team-avatar-edit-btn"
            :disabled="teamAvatarUploading"
            title="修改分队头像"
            @click="openTeamAvatarPicker"
          >
            <Loader2 v-if="teamAvatarUploading" class="size-4 animate-spin" />
            <Pencil v-else class="size-4" />
          </button>
          <input
            ref="teamAvatarInputRef"
            type="file"
            accept="image/png,image/jpeg,image/webp"
            class="hidden"
            @change="handleTeamAvatarChange"
          />
        </div>
        <div class="team-info-main">
          <div class="title-row">
            <h2 class="serif-font">{{ teamName }}</h2>
            <Badge variant="outline" class="border-green-200 bg-green-50 text-green-700 text-xs font-medium">
              {{ team?.status === 0 ? '未启用' : '进行中' }}
            </Badge>
          </div>
          <p class="team-desc">{{ teamIntro }}</p>
          <div class="team-meta">
            <span><User class="size-4 shrink-0" /> 驻县教师：{{ team?.instructor_name || '-' }}</span>
            <span><Users class="size-4 shrink-0" /> 成员：{{ memberTotal }} 人</span>
            <span><MapPin class="size-4 shrink-0" /> 实习地：{{ teamLocation }}</span>
            <span><GraduationCap class="size-4 shrink-0" /> 学校：{{ team?.school_name || '-' }}</span>
          </div>
        </div>
      </div>

      <div class="team-tabs mt-20">
        <span
          class="tab"
          :class="{ active: activeTab === 'home' }"
          :style="activeTab === 'home' ? { color: primaryColor, borderBottomColor: primaryColor } : {}"
          @click="activeTab = 'home'"
        >分队首页</span>
        <span
          class="tab"
          :class="{ active: activeTab === 'members' }"
          :style="activeTab === 'members' ? { color: primaryColor, borderBottomColor: primaryColor } : {}"
          @click="activeTab = 'members'"
        >分队成员</span>
        <Button v-if="canManageStudentAccounts" type="button" variant="outline" class="ml-auto mr-4" @click="openStudentManagement">管理本队学生</Button>
      </div>
    </Card>

    <div v-if="activeTab === 'home'">
      <div class="grid grid-cols-1 lg:grid-cols-4 gap-8 mt-30">
        <div class="lg:col-span-3">
          <Card class="team-section-card border-0 shadow-none animate-fade-in-up" style="animation-delay: 0.1s">
            <div class="section-header">
              <div class="title-wrap">
                <span class="line" :style="{ backgroundColor: primaryColor }"></span>
                <h3 class="serif-font">分队简介</h3>
              </div>
            </div>
            <p class="intro-text mt-20">{{ teamIntro }}</p>
            <div class="team-tags mt-15">
              <Badge variant="outline" class="border-green-200 bg-green-50 text-green-700 mr-10 rounded-full">{{ teamLocation }}</Badge>
              <Badge v-if="team?.school_name" variant="outline" class="border-green-200 bg-green-50 text-green-700 mr-10 rounded-full">
                {{ team.school_name }}
              </Badge>
              <Badge v-if="team?.instructor_name" variant="outline" class="border-green-200 bg-green-50 text-green-700 rounded-full">
                {{ team.instructor_name }}
              </Badge>
            </div>
          </Card>

          <Card class="team-section-card border-0 shadow-none mt-30 animate-fade-in-up" style="animation-delay: 0.2s">
            <div class="section-header">
              <div class="title-wrap">
                <span class="line" :style="{ backgroundColor: primaryColor }"></span>
                <h3 class="serif-font">分队形象</h3>
              </div>
              <Button v-if="!routeTeamId && canManageTeamAvatar" variant="outline" size="sm" class="team-image-edit-btn" @click="toggleImageEdit">
                <Pencil class="size-4 shrink-0" />
                {{ imageEditMode ? '完成' : '编辑' }}
              </Button>
            </div>
            <div class="image-gallery mt-20">
              <div v-if="teamImageLoading" class="flex items-center justify-center py-12 w-full">
                <Loader2 class="size-6 animate-spin text-muted-foreground" />
              </div>
              <template v-else>
                <div
                  v-for="image in displayTeamImages"
                  :key="image.key"
                  class="gallery-item-shell"
                  :class="{ 'gallery-item-uploaded': image.deletable }"
                >
                  <button
                    type="button"
                    class="gallery-item"
                    :title="`${image.alt}，点击查看大图`"
                    @click="previewTeamImage(image)"
                  >
                    <img :src="image.url" class="gallery-img" :class="{ 'gallery-img-uploaded': image.deletable }" :alt="image.alt" />
                    <span class="gallery-view-mask">
                      <Eye class="size-5" />
                      查看大图
                    </span>
                  </button>
                  <button
                    v-if="imageEditMode && image.deletable"
                    type="button"
                    class="image-delete-btn"
                    :disabled="deletingImageId === image.id"
                    title="删除图片"
                    @click.stop="deleteTeamImage(image)"
                  >
                    <Loader2 v-if="deletingImageId === image.id" class="size-4 animate-spin" />
                    <Trash2 v-else class="size-4" />
                  </button>
                </div>
                <button
                  v-if="!routeTeamId && canManageTeamAvatar"
                  type="button"
                  class="gallery-add-card"
                  :disabled="teamImageUploading"
                  title="新增图片"
                  @click="openTeamImagePicker"
                >
                  <Loader2 v-if="teamImageUploading" class="size-7 animate-spin" />
                  <template v-else>
                    <span class="add-card-plus" aria-hidden="true"></span>
                    <span class="add-card-label">新增图片</span>
                  </template>
                </button>
              </template>
              <div v-if="!teamImageLoading && displayTeamImages.length === 0 && routeTeamId" class="flex items-center justify-center py-12 text-muted-foreground gap-2 w-full">
                <ImageIcon class="size-8" />
                <p class="text-sm">暂无分队图片</p>
              </div>
              <input ref="teamImageInputRef" type="file" accept="image/*" class="hidden" @change="handleTeamImageChange" />
            </div>
          </Card>

          <Card class="team-section-card border-0 shadow-none mt-30 animate-fade-in-up" style="animation-delay: 0.3s">
            <div class="section-header">
              <div class="title-wrap">
                <span class="line" :style="{ backgroundColor: primaryColor }"></span>
                <h3 class="serif-font">分队动态</h3>
              </div>
            </div>
            <div class="team-posts mt-20 min-h-[96px]">
              <div v-if="feedLoading" class="flex items-center justify-center py-12">
                <Loader2 class="size-6 animate-spin text-muted-foreground" />
              </div>
              <template v-else>
                <div v-if="teamPosts.length === 0" class="flex flex-col items-center justify-center py-8 text-muted-foreground gap-2">
                  <Inbox class="size-8" />
                  <p class="text-sm">暂无分队动态</p>
                </div>
                <div class="post-item-simple" v-for="p in teamPosts" :key="p.id" @click="openArticle(p.id)">
                  <img v-if="articleCover(p)" :src="articleCover(p)" class="post-cover" />
                  <div v-else class="post-cover placeholder-cover">{{ p.title.slice(0, 1) }}</div>
                  <div class="post-info">
                    <div class="title-row">
                      <h4 class="title serif-font">{{ p.title }}</h4>
                      <Badge
                        variant="outline"
                        class="border-green-200 bg-green-50 text-green-700 ml-10 text-[11px] shrink-0"
                      >
                        {{ p.category_name || '动态' }}
                      </Badge>
                    </div>
                    <p class="summary">{{ articleSummary(p) }}</p>
                    <div class="meta">
                      <div class="author-date">
                        <span class="author">发布人：{{ p.author_name || '匿名' }}</span>
                        <span class="date">{{ formatTime(p.publish_time || p.gmt_modified || p.gmt_create) }}</span>
                      </div>
                      <div class="stats ml-auto">
                        <span><Eye class="size-3.5 shrink-0" /> {{ p.view_count || 0 }}</span>
                        <span><ThumbsUp class="size-3.5 shrink-0" /> {{ p.like_count || 0 }}</span>
                        <span><MessageSquare class="size-3.5 shrink-0" /> {{ p.comment_count || 0 }}</span>
                      </div>
                    </div>
                  </div>
                </div>
              </template>
            </div>
            <div v-if="teamFeedTotal > teamFeedPageSize" class="team-feed-pagination mt-20">
              <Pagination
                v-model:page="teamFeedPageNo"
                :total="teamFeedTotal"
                :items-per-page="teamFeedPageSize"
                @update:page="loadFeed"
              >
                <PaginationContent>
                  <PaginationPrevious />
                  <template v-for="(page, index) in visibleTeamFeedPages" :key="index">
                    <PaginationEllipsis v-if="page === '...'" />
                    <PaginationItem v-else :value="Number(page)" :is-active="Number(page) === teamFeedPageNo">
                      {{ page }}
                    </PaginationItem>
                  </template>
                  <PaginationNext />
                </PaginationContent>
              </Pagination>
            </div>
          </Card>
        </div>

        <div class="lg:col-span-1">
          <Card class="side-section border-0 shadow-none animate-fade-in-up" style="animation-delay: 0.2s">
            <div class="section-header">
              <h3>分队数据概览</h3>
              <Button variant="link" class="text-muted-foreground h-auto p-0" @click="$router.push('/web/dynamics')">更多数据 &gt;</Button>
            </div>
            <div class="mini-stats-grid mt-20">
              <div class="mini-stat" v-for="s in teamStats" :key="s.label">
                <component :is="s.icon" class="size-5 p-2.5 box-content bg-slate-50 rounded-lg shrink-0" :style="{ color: s.color }" />
                <div class="details">
                  <div class="val">{{ s.value }}</div>
                  <div class="label">{{ s.label }}</div>
                </div>
              </div>
            </div>
          </Card>

          <Card v-if="!routeTeamId" class="side-section border-0 shadow-none mt-30 animate-fade-in-up" style="animation-delay: 0.3s">
            <div class="section-header">
              <h3>草稿箱</h3>
              <Button variant="link" class="text-muted-foreground h-auto p-0" @click="$router.push('/web/submit?tab=drafts')">全部草稿 &gt;</Button>
            </div>
            <div class="draft-list mt-20 min-h-[96px]">
              <div v-if="draftLoading" class="flex items-center justify-center py-12">
                <Loader2 class="size-6 animate-spin text-muted-foreground" />
              </div>
              <template v-else>
                <div v-if="drafts.length === 0" class="flex flex-col items-center justify-center py-8 text-muted-foreground gap-2">
                  <Inbox class="size-8" />
                  <p class="text-sm">暂无草稿</p>
                </div>
                <div class="draft-item" v-for="d in drafts" :key="d.id" @click="$router.push(`/web/submit?article_id=${d.id}`)">
                  <img v-if="articleCover(d)" :src="articleCover(d)" class="draft-img" />
                  <div v-else class="draft-img placeholder-cover">{{ d.title.slice(0, 1) }}</div>
                  <div class="draft-info">
                    <div class="title serif-font">{{ d.title }}</div>
                    <div class="time">最后编辑：{{ formatTime(d.gmt_modified || d.gmt_create) }}</div>
                  </div>
                  <Badge variant="outline" class="border-gray-200 bg-gray-50 text-gray-600">草稿</Badge>
                </div>
              </template>
            </div>
            <Button variant="outline" class="w-full mt-5 rounded-full border-green-300 text-green-700 hover:bg-green-50 hover:text-green-800" @click="$router.push('/web/submit')">发布稿件</Button>
          </Card>

          <Card class="side-section border-0 shadow-none mt-30 animate-fade-in-up" style="animation-delay: 0.4s">
            <div class="section-header">
              <h3>快捷操作</h3>
            </div>
            <div class="quick-grid mt-20">
              <div class="quick-item" @click="$router.push('/web/submit')">
                <PenSquare class="icon green size-5" />
                <span>新建投稿</span>
              </div>
              <button v-if="canManageStudentAccounts" type="button" class="quick-item" @click="openStudentManagement">
                <User class="icon orange size-5" />
                <span>学生管理</span>
              </button>
              <div v-else class="quick-item" @click="$router.push('/web/team-members')">
                <User class="icon orange size-5" />
                <span>查看成员</span>
              </div>
              <div class="quick-item" @click="$router.push('/web/dynamics')">
                <Compass class="icon purple size-5" />
                <span>分队动态</span>
              </div>
            </div>
          </Card>

          <Card class="side-section border-0 shadow-none mt-30 animate-fade-in-up" style="animation-delay: 0.5s">
            <div class="section-header">
              <h3>帮助中心</h3>
            </div>
            <div class="help-links mt-20">
              <div class="help-link" @click="$router.push('/web/submit')"><BookOpen class="size-4 shrink-0" /> 投稿指南</div>
            </div>
          </Card>
        </div>
      </div>
    </div>

    <div v-else-if="activeTab === 'members'" class="mt-30">
      <TeamMembers />
    </div>

    <div
      v-if="selectedTeamImage"
      class="team-image-preview-overlay"
      role="dialog"
      aria-modal="true"
      :aria-label="selectedTeamImage.alt"
      @click.self="closeTeamImagePreview"
    >
      <div class="team-image-preview-dialog">
        <div class="team-image-preview-header">
          <div>
            <h3>{{ selectedTeamImage.alt }}</h3>
            <p>第 {{ selectedTeamImageIndex + 1 }} 张 / 共 {{ displayTeamImages.length }} 张</p>
          </div>
          <button type="button" class="preview-icon-btn" title="关闭" @click="closeTeamImagePreview">
            <X class="size-5" />
          </button>
        </div>
        <div class="team-image-preview-stage">
          <button
            v-if="displayTeamImages.length > 1"
            type="button"
            class="preview-nav-btn preview-nav-prev"
            title="上一张"
            @click="showPreviousTeamImage"
          >
            <ChevronLeft class="size-7" />
          </button>
          <img :src="selectedTeamImage.url" class="team-image-preview" :alt="selectedTeamImage.alt" />
          <button
            v-if="displayTeamImages.length > 1"
            type="button"
            class="preview-nav-btn preview-nav-next"
            title="下一张"
            @click="showNextTeamImage"
          >
            <ChevronRight class="size-7" />
          </button>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import axios from 'axios'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/store/theme'
import TeamMembers from './TeamMembers.vue'
import {
  userContentApi,
  type ArticleInfo,
  type TeamImageInfo,
  type TeamOptionInfo,
  type UserProfileInfo,
} from '@/api/content'
import { adminFoundationApi } from '@/api/adminFoundation'
import { userAuthApi, type AuthUserInfo } from '@/api/auth'
import { getStoredUser, setStoredUser } from '@/utils/session'
import { getRoleGroup } from '@/utils/roles'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'

import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Avatar, AvatarImage, AvatarFallback } from '@/components/ui/avatar'
import { Card } from '@/components/ui/card'
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationNext,
  PaginationPrevious,
} from '@/components/ui/pagination'
import {
  Loader2,
  User,
  Users,
  MapPin,
  GraduationCap,
  Eye,
  ThumbsUp,
  MessageSquare,
  PenSquare,
  FileText,
  Compass,
  BookOpen,
  Star,
  Inbox,
  Image as ImageIcon,
  Plus,
  Pencil,
  Trash2,
  X,
  ChevronLeft,
  ChevronRight,
} from 'lucide-vue-next'

interface TeamGalleryImage {
  key: string
  id?: number
  url: string
  alt: string
  deletable: boolean
}

const router = useRouter()
const route = useRoute()
const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)

const activeTab = ref('home')

const currentUser = ref<AuthUserInfo | null>(getStoredUser())
const team = ref<TeamOptionInfo | null>(null)
const members = ref<UserProfileInfo[]>([])
const teamPosts = ref<ArticleInfo[]>([])
const drafts = ref<ArticleInfo[]>([])
const teamImages = ref<TeamImageInfo[]>([])
const feedLoading = ref(false)
const draftLoading = ref(false)
const teamImageLoading = ref(false)
const teamImageUploading = ref(false)
const teamAvatarUploading = ref(false)
const canManageTeamAvatar = ref(false)
const imageEditMode = ref(false)
const deletingImageId = ref<number | null>(null)
const teamImageInputRef = ref<HTMLInputElement | null>(null)
const teamAvatarInputRef = ref<HTMLInputElement | null>(null)
const selectedTeamImageKey = ref('')
const memberTotalCount = ref(0)
const teamFeedPageNo = ref(1)
const teamFeedPageSize = 5
const teamFeedTotal = ref(0)
const routeTeamId = computed(() => {
  const value = Number(route.params.id)
  return Number.isFinite(value) && value > 0 ? value : undefined
})
const isAdminRouteView = computed(() => Boolean(routeTeamId.value && getRoleGroup(currentUser.value?.role_code) === 'admin'))
const currentTeamId = computed(() => team.value?.id || routeTeamId.value || currentUser.value?.team_id || undefined)
const canManageStudentAccounts = computed(() => {
  const user = currentUser.value
  return Boolean(user && ['TEACHER', 'INSTRUCTOR'].includes(user.role_code)
    && currentTeamId.value && team.value?.status !== 0
    && (user.team_id === currentTeamId.value || team.value?.instructor_id === user.id))
})
const openStudentManagement = () => {
  if (!canManageStudentAccounts.value) return
  void router.push({ name: 'TeacherStudents', query: { team_id: String(currentTeamId.value) } })
}
const teamName = computed(() => team.value?.team_name || (routeTeamId.value ? '分队主页' : currentUser.value?.team_name || '我的分队'))
const teamIntro = computed(() => team.value?.intro || '暂无分队简介，后续可由管理员在分队管理中维护。')
const teamLocation = computed(() => team.value?.region || (routeTeamId.value ? '-' : currentUser.value?.team_name || '-'))
const teamCover = computed(() => team.value?.avatar_url || team.value?.cover_url || team.value?.banner_url || '')
const memberTotal = computed(() => memberTotalCount.value || members.value.length)
const bannerStyle = computed(() => {
  if (team.value?.banner_url) {
    return {
      backgroundImage: `linear-gradient(135deg, rgba(var(--primary-color-rgb), 0.24), rgba(255,255,255,0.84)), url(${team.value.banner_url})`,
    }
  }
  return { background: 'linear-gradient(135deg, var(--primary-color-light) 0%, #fff 100%)' }
})

const teamStats = computed(() => {
  const articles = teamPosts.value
  const totalViews = sumBy(articles, 'view_count')
  const totalLikes = sumBy(articles, 'like_count')
  const totalComments = sumBy(articles, 'comment_count')
  const totalFavorites = sumBy(articles, 'favorite_count')

  return [
    { label: '成员数', value: String(memberTotal.value), icon: Users, color: primaryColor.value },
    { label: '动态数', value: String(teamFeedTotal.value || articles.length), icon: FileText, color: '#3498db' },
    { label: '阅读量', value: String(totalViews), icon: Eye, color: primaryColor.value },
    { label: '点赞数', value: String(totalLikes), icon: ThumbsUp, color: '#e74c3c' },
    { label: '评论数', value: String(totalComments), icon: MessageSquare, color: '#f1c40f' },
    { label: '收藏数', value: String(totalFavorites), icon: Star, color: '#9b59b6' },
  ]
})

const teamFeedTotalPages = computed(() => Math.max(1, Math.ceil(teamFeedTotal.value / teamFeedPageSize)))
const visibleTeamFeedPages = computed(() => visiblePagesOf(teamFeedPageNo.value, teamFeedTotalPages.value))
const displayTeamImages = computed(() => {
  const images: TeamGalleryImage[] = []
  if (team.value?.banner_url) {
    images.push({ key: 'banner', url: team.value.banner_url, alt: '分队横幅', deletable: false })
  }
  if (team.value?.cover_url && team.value.cover_url !== team.value.banner_url) {
    images.push({ key: 'cover', url: team.value.cover_url, alt: '分队封面', deletable: false })
  }
  teamImages.value.forEach((image, index) => {
    if (image.url) {
      images.push({
        key: `team-image-${image.id || index}`,
        id: image.id,
        url: image.url,
        alt: image.file_name || image.fileName || '分队图片',
        deletable: Boolean(image.id),
      })
    }
  })
  return images
})
const selectedTeamImageIndex = computed(() => displayTeamImages.value.findIndex(image => image.key === selectedTeamImageKey.value))
const selectedTeamImage = computed(() => {
  const index = selectedTeamImageIndex.value
  return index >= 0 ? displayTeamImages.value[index] : null
})
onMounted(async () => {
  window.addEventListener('keydown', handleTeamImagePreviewKeydown)
  await loadCurrentUser()
  await loadTeamAvatarPermission()
  await loadTeam()
  await Promise.all([loadMembers(), loadTeamImages(), loadFeed(), loadDrafts()])
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleTeamImagePreviewKeydown)
})

async function loadCurrentUser() {
  try {
    const user = await userAuthApi.me()
    currentUser.value = user
    setStoredUser(user)
  } catch {
    currentUser.value = getStoredUser()
  }
}

async function loadTeamAvatarPermission() {
  canManageTeamAvatar.value = false
  if (routeTeamId.value || !currentUser.value?.team_id) return
  try {
    canManageTeamAvatar.value = await userContentApi.canManageMyTeamAvatar()
  } catch {
    canManageTeamAvatar.value = false
  }
}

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

  if (!team.value && currentUser.value?.team_id) {
    try {
      team.value = await userContentApi.teamHome(currentUser.value.team_id)
    } catch {
      team.value = null
    }
  }
}

async function loadMembers() {
  if (!currentTeamId.value) {
    members.value = []
    memberTotalCount.value = 0
    return
  }

  const page = isAdminRouteView.value
    ? await adminFoundationApi.getTeamMembers(currentTeamId.value, { page_no: 1, page_size: 1 })
    : await userContentApi.teamMembers(currentTeamId.value, { page_no: 1, page_size: 1 })
  members.value = page.items || []
  memberTotalCount.value = Number(page.total || 0)
}

async function loadTeamImages() {
  teamImageLoading.value = true
  try {
    if (routeTeamId.value) {
      teamImages.value = isAdminRouteView.value
        ? await adminFoundationApi.getTeamImages(routeTeamId.value)
        : await userContentApi.teamImages(routeTeamId.value)
      return
    }
    teamImages.value = await userContentApi.myTeamImages()
  } catch {
    teamImages.value = []
  } finally {
    teamImageLoading.value = false
  }
}

function toggleImageEdit() {
  if (!canManageTeamAvatar.value) return
  imageEditMode.value = !imageEditMode.value
}

function openTeamImagePicker() {
  if (!canManageTeamAvatar.value || teamImageUploading.value) return
  teamImageInputRef.value?.click()
}

function openTeamAvatarPicker() {
  if (!canManageTeamAvatar.value || teamAvatarUploading.value) return
  teamAvatarInputRef.value?.click()
}

async function handleTeamAvatarChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    toast.warning('头像仅支持 JPG、PNG 或 WebP')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    toast.warning('头像大小不能超过 5MB')
    return
  }

  const form = new FormData()
  form.append('file', file)
  teamAvatarUploading.value = true
  try {
    const result = await userContentApi.uploadMyTeamAvatar(form)
    if (result?.url && team.value) {
      team.value = { ...team.value, avatar_url: result.url }
    }
    toast.success('分队头像已更新')
  } catch (error) {
    toast.error(resolveErrorMessage(error, '分队头像更新失败'))
  } finally {
    teamAvatarUploading.value = false
  }
}

function previewTeamImage(image: TeamGalleryImage) {
  if (!image?.url || imageEditMode.value) return
  selectedTeamImageKey.value = image.key
}

function closeTeamImagePreview() {
  selectedTeamImageKey.value = ''
}

function showPreviousTeamImage() {
  const images = displayTeamImages.value
  if (!images.length) return
  const currentIndex = selectedTeamImageIndex.value < 0 ? 0 : selectedTeamImageIndex.value
  const nextIndex = (currentIndex - 1 + images.length) % images.length
  selectedTeamImageKey.value = images[nextIndex].key
}

function showNextTeamImage() {
  const images = displayTeamImages.value
  if (!images.length) return
  const currentIndex = selectedTeamImageIndex.value < 0 ? 0 : selectedTeamImageIndex.value
  const nextIndex = (currentIndex + 1) % images.length
  selectedTeamImageKey.value = images[nextIndex].key
}

function handleTeamImagePreviewKeydown(event: KeyboardEvent) {
  if (!selectedTeamImage.value) return
  if (event.key === 'Escape') {
    event.preventDefault()
    closeTeamImagePreview()
    return
  }
  if (event.key === 'ArrowLeft') {
    event.preventDefault()
    showPreviousTeamImage()
    return
  }
  if (event.key === 'ArrowRight') {
    event.preventDefault()
    showNextTeamImage()
  }
}

async function handleTeamImageChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || !canManageTeamAvatar.value) return
  if (!file.type.startsWith('image/')) {
    toast.warning('请选择图片文件')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    toast.warning('图片不能超过 10MB')
    return
  }

  const form = new FormData()
  form.append('file', file)
  teamImageUploading.value = true
  try {
    const image = await userContentApi.uploadMyTeamImage(form)
    if (image?.url) {
      teamImages.value = [...teamImages.value, image]
    } else {
      await loadTeamImages()
    }
    toast.success('图片已新增')
  } catch (error) {
    const message = resolveErrorMessage(error, '图片上传失败')
    console.error('team image upload failed:', error)
    toast.error(message)
    window.alert(`分队图片上传失败：${message}`)
  } finally {
    teamImageUploading.value = false
  }
}

async function deleteTeamImage(image: { id?: number }) {
  if (!canManageTeamAvatar.value || !image.id || deletingImageId.value) return
  try {
    await confirm('删除后该图片将不再展示，确认删除吗？', '删除图片', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  deletingImageId.value = image.id
  try {
    await userContentApi.deleteMyTeamImage(image.id)
    teamImages.value = teamImages.value.filter((item) => item.id !== image.id)
    toast.success('图片已删除')
  } catch {
    toast.error('删除失败')
  } finally {
    deletingImageId.value = null
  }
}

async function loadFeed() {
  if (!currentTeamId.value) {
    teamPosts.value = []
    teamFeedTotal.value = 0
    return
  }
  feedLoading.value = true
  try {
    const page = await userContentApi.feed({
      page_no: teamFeedPageNo.value,
      page_size: teamFeedPageSize,
      team_id: currentTeamId.value,
      sort: 'latest',
      time_range: 'all',
    })
    teamPosts.value = page.items || []
    teamFeedTotal.value = Number(page.total || 0)
  } finally {
    feedLoading.value = false
  }
}

async function loadDrafts() {
  if (routeTeamId.value) {
    drafts.value = []
    return
  }
  draftLoading.value = true
  try {
    const page = await userContentApi.drafts({ page_no: 1, page_size: 3 })
    drafts.value = page.items || []
  } finally {
    draftLoading.value = false
  }
}

function openArticle(articleId: number) {
  router.push(`/web/articles/${articleId}`)
}

function formatTime(value?: string | null) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const pad = (num: number) => String(num).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function stripHtml(value?: string | null) {
  return String(value || '').replace(/<[^>]*>/g, '').replace(/&nbsp;/g, ' ').trim()
}

function articleSummary(article: ArticleInfo) {
  return article.summary || stripHtml(article.content) || '暂无摘要'
}

function articleCover(article: ArticleInfo) {
  return article.cover_url || article.assets?.[0]?.url || teamCover.value || ''
}

function sumBy(items: ArticleInfo[], key: 'view_count' | 'like_count' | 'comment_count' | 'favorite_count') {
  return items.reduce((sum, item) => sum + Number(item[key] || 0), 0)
}

function visiblePagesOf(current: number, total: number) {
  const pages: Array<number | string> = []
  if (total <= 7) {
    for (let index = 1; index <= total; index += 1) pages.push(index)
    return pages
  }

  pages.push(1)
  if (current - 1 > 2) pages.push('...')

  const start = Math.max(2, current - 1)
  const end = Math.min(total - 1, current + 1)
  for (let index = start; index <= end; index += 1) pages.push(index)

  if (current + 1 < total - 1) pages.push('...')
  pages.push(total)
  return pages
}

function resolveErrorMessage(error: unknown, fallback: string) {
  if (axios.isAxiosError(error)) {
    const message = error.response?.data?.message
    if (typeof message === 'string' && message.trim()) {
      return message
    }
  }
  if (error instanceof Error && error.message.trim()) {
    return error.message
  }
  return fallback
}
</script>

<style scoped lang="scss">
.user-my-team {
  .team-header-card {
    border: none;
    border-radius: 20px;
    overflow: hidden;
    position: relative;
    padding-top: 60px;

    .team-banner-mask {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 120px;
      opacity: 0.92;
      background-position: center;
      background-size: cover;
    }

    .team-header-content {
      position: relative;
      z-index: 1;
      padding: 0 30px;
      display: flex;
      align-items: flex-end;
      gap: 30px;

      .team-avatar-wrap {
        position: relative;
        border: 4px solid #fff;
        border-radius: 50%;
        box-shadow: 0 5px 15px rgba(0,0,0,0.1);

        .team-avatar-edit-btn {
          position: absolute;
          right: -6px;
          bottom: -2px;
          width: 30px;
          height: 30px;
          display: flex;
          align-items: center;
          justify-content: center;
          border: 2px solid #fff;
          border-radius: 50%;
          background: var(--primary-color);
          color: #fff;
          cursor: pointer;
          transition: transform 0.2s ease, opacity 0.2s ease;

          &:hover:not(:disabled) {
            transform: scale(1.08);
          }

          &:disabled {
            cursor: wait;
            opacity: 0.75;
          }
        }
      }

      .team-info-main {
        flex: 1;
        padding-bottom: 10px;

        .title-row {
          display: flex;
          align-items: center;
          gap: 15px;

          h2 {
            margin: 0;
            font-size: 24px;
            color: #0f172a;
          }
        }

        .team-desc {
          font-size: 14px;
          color: #64748b;
          line-height: 1.6;
          margin: 15px 0;
        }

        .team-meta {
          display: flex;
          flex-wrap: wrap;
          gap: 18px 25px;
          font-size: 13px;
          color: #64748b;

          span {
            display: flex;
            align-items: center;
            gap: 6px;
          }
        }
      }
    }

    .team-tabs {
      display: flex;
      gap: 40px;
      padding: 0 30px;
      border-top: 1px solid #f0f2f5;

      .tab {
        padding: 15px 0;
        font-size: 15px;
        cursor: pointer;
        border-bottom: 3px solid transparent;
        color: #64748b;
        transition: all 0.3s;

        &:hover {
          color: var(--primary-color);
        }

        &.active {
          font-weight: bold;
        }
      }
    }
  }

  .team-section-card {
    background: #fff;
    padding: 30px;
    border-radius: 20px;

    .section-header {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .title-wrap {
        display: flex;
        align-items: center;
        gap: 12px;

        .line {
          width: 4px;
          height: 18px;
          border-radius: 2px;
        }

        h3 {
          margin: 0;
          font-size: 18px;
          color: #0f172a;
        }
      }
    }

    .intro-text {
      font-size: 14px;
      color: #475569;
      line-height: 1.8;
    }

    .image-gallery {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(132px, 132px));
      gap: 15px;

      .gallery-item-shell {
        position: relative;
        width: 132px;
        aspect-ratio: 1 / 1;
      }

      .gallery-item {
        position: relative;
        width: 100%;
        height: 100%;
        overflow: hidden;
        border-radius: 12px;
        border: none;
        padding: 0;
        background: #f8fafc;
        cursor: pointer;
        box-shadow: inset 0 0 0 1px rgba(148, 163, 184, 0.18);
        transition: transform 0.2s ease, box-shadow 0.2s ease;

        &:hover,
        &:focus-visible {
          transform: translateY(-2px);
          box-shadow: 0 14px 30px rgba(15, 23, 42, 0.14);

          .gallery-view-mask {
            opacity: 1;
          }
        }

        &:focus-visible {
          outline: 2px solid rgba(var(--primary-color-rgb), 0.5);
          outline-offset: 3px;
        }
      }

      .gallery-item-uploaded {
        box-shadow: 0 4px 14px rgba(15, 23, 42, 0.08);
      }

      .gallery-img {
        width: 100%;
        height: 100%;
        border-radius: 12px;
        object-fit: cover;
      }

      .gallery-img-uploaded {
        object-fit: cover;
      }

      .gallery-view-mask {
        position: absolute;
        inset: 0;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        gap: 8px;
        background: linear-gradient(180deg, rgba(15, 23, 42, 0.18), rgba(15, 23, 42, 0.62));
        color: #fff;
        font-size: 13px;
        font-weight: 700;
        opacity: 0;
        transition: opacity 0.2s ease;
      }

      .gallery-add-card {
        width: 132px;
        aspect-ratio: 1 / 1;
        min-height: 132px;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        gap: 14px;
        border: 2px solid #9ca3af;
        border-radius: 20px;
        background: #fff;
        color: #9ca3af;
        cursor: pointer;
        transition: transform 0.2s ease, box-shadow 0.2s ease;

        .add-card-plus {
          position: relative;
          width: 72px;
          height: 72px;

          &::before,
          &::after {
            content: '';
            position: absolute;
            left: 50%;
            top: 50%;
            background: currentColor;
            transform: translate(-50%, -50%);
            border-radius: 999px;
          }

          &::before {
            width: 48px;
            height: 2px;
          }

          &::after {
            width: 2px;
            height: 48px;
          }
        }

        .add-card-label {
          font-size: 14px;
          font-weight: 500;
          line-height: 1;
          color: #9ca3af;
        }

        &:hover:not(:disabled) {
          transform: translateY(-1px);
          box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
        }

        &:disabled {
          cursor: not-allowed;
          opacity: 0.7;
        }
      }

      .image-delete-btn {
        position: absolute;
        top: 8px;
        right: 8px;
        width: 32px;
        height: 32px;
        display: grid;
        place-items: center;
        border: none;
        border-radius: 999px;
        background: rgba(15, 23, 42, 0.72);
        color: #fff;
        cursor: pointer;
        transition: background 0.2s, transform 0.2s;

        &:hover:not(:disabled) {
          background: #dc2626;
          transform: scale(1.04);
        }

        &:disabled {
          cursor: not-allowed;
          opacity: 0.8;
        }
      }
    }

    .team-image-preview-overlay {
      position: fixed;
      inset: 0;
      z-index: 60;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
      background: rgba(15, 23, 42, 0.42);
      backdrop-filter: blur(6px);
    }

    .team-image-preview-dialog {
      width: min(960px, 88vw);
      max-height: 88vh;
      display: flex;
      flex-direction: column;
      overflow: hidden;
      border-radius: 18px;
      background: #fff;
      border: 1px solid rgba(226, 232, 240, 0.94);
      box-shadow: 0 28px 90px rgba(15, 23, 42, 0.34);
    }

    .team-image-preview-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
      padding: 16px 18px;
      border-bottom: 1px solid #eef2f7;

      h3 {
        margin: 0;
        color: #0f172a;
        font-size: 17px;
        font-weight: 800;
      }

      p {
        margin: 4px 0 0;
        color: #64748b;
        font-size: 12px;
      }
    }

    .preview-icon-btn,
    .preview-nav-btn {
      display: grid;
      place-items: center;
      border: none;
      color: #334155;
      cursor: pointer;
      transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
    }

    .preview-icon-btn {
      width: 36px;
      height: 36px;
      border-radius: 999px;
      background: #f1f5f9;

      &:hover {
        background: #e2e8f0;
        color: #0f172a;
      }
    }

    .team-image-preview-stage {
      position: relative;
      min-height: 360px;
      max-height: calc(88vh - 72px);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px 70px;
      background: #f8fafc;
    }

    .preview-nav-btn {
      position: absolute;
      top: 50%;
      z-index: 1;
      width: 46px;
      height: 46px;
      border-radius: 999px;
      background: #fff;
      box-shadow: 0 12px 30px rgba(15, 23, 42, 0.18);
      transform: translateY(-50%);

      &:hover {
        color: var(--primary-color);
        background: #f8fafc;
        transform: translateY(-50%) scale(1.04);
      }
    }

    .preview-nav-prev {
      left: 18px;
    }

    .preview-nav-next {
      right: 18px;
    }

    .team-image-preview {
      max-width: 100%;
      max-height: calc(88vh - 140px);
      border-radius: 12px;
      object-fit: contain;
      box-shadow: 0 18px 50px rgba(15, 23, 42, 0.16);
      background: #fff;
    }

    .team-image-edit-btn {
      border-color: #dbe4ee;
      color: #475569;
      border-radius: 999px;
    }
  }

  .team-image-preview-overlay {
    position: fixed;
    inset: 0;
    z-index: 1000;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px;
    background: rgba(15, 23, 42, 0.42);
    backdrop-filter: blur(6px);
  }

  .team-image-preview-dialog {
    width: min(960px, 88vw);
    max-height: 88vh;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    border: 1px solid rgba(226, 232, 240, 0.94);
    border-radius: 18px;
    background: #fff;
    box-shadow: 0 28px 90px rgba(15, 23, 42, 0.34);
  }

  .team-image-preview-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 16px 18px;
    border-bottom: 1px solid #eef2f7;

    h3 {
      margin: 0;
      color: #0f172a;
      font-size: 17px;
      font-weight: 800;
    }

    p {
      margin: 4px 0 0;
      color: #64748b;
      font-size: 12px;
    }
  }

  .preview-icon-btn,
  .preview-nav-btn {
    display: grid;
    place-items: center;
    border: none;
    color: #334155;
    cursor: pointer;
    transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
  }

  .preview-icon-btn {
    width: 36px;
    height: 36px;
    border-radius: 999px;
    background: #f1f5f9;

    &:hover {
      background: #e2e8f0;
      color: #0f172a;
    }
  }

  .team-image-preview-stage {
    position: relative;
    min-height: 360px;
    max-height: calc(88vh - 72px);
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px 70px;
    background: #f8fafc;
  }

  .preview-nav-btn {
    position: absolute;
    top: 50%;
    z-index: 1;
    width: 46px;
    height: 46px;
    border-radius: 999px;
    background: #fff;
    box-shadow: 0 12px 30px rgba(15, 23, 42, 0.18);
    transform: translateY(-50%);

    &:hover {
      color: var(--primary-color);
      background: #f8fafc;
      transform: translateY(-50%) scale(1.04);
    }
  }

  .preview-nav-prev {
    left: 18px;
  }

  .preview-nav-next {
    right: 18px;
  }

  .team-image-preview {
    max-width: 100%;
    max-height: calc(88vh - 140px);
    border-radius: 12px;
    object-fit: contain;
    box-shadow: 0 18px 50px rgba(15, 23, 42, 0.16);
    background: #fff;
  }

  .team-posts,
  .draft-list {
    min-height: 96px;
  }

  .post-item-simple {
    display: flex;
    gap: 16px;
    padding: 24px 0;
    border-bottom: 1px solid #f0f2f5;
    cursor: pointer;

    &:last-child {
      border-bottom: none;
    }

    &:hover .title {
      color: var(--primary-color);
    }

    .post-cover {
      width: 180px;
      height: 115px;
      border-radius: 12px;
      object-fit: cover;
      background: var(--primary-color-light);
      flex-shrink: 0;
    }

    .post-info {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;

      .title-row {
        display: flex;
        align-items: center;
        flex-wrap: wrap;
        gap: 6px;

        .title {
          margin: 0;
          color: #1e293b;
          font-size: 17px;
          font-weight: bold;
          transition: color 0.2s;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
          max-width: 100%;
        }
      }

      .summary {
        display: -webkit-box;
        overflow: hidden;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        color: #64748b;
        font-size: 13px;
        line-height: 1.5;
        margin: 8px 0 12px;
      }

      .meta {
        display: flex;
        align-items: center;
        justify-content: space-between;
        flex-wrap: wrap;
        gap: 12px;
        color: #94a3b8;
        font-size: 12px;
        margin-top: auto;
        min-width: 0;

        .author-date {
          display: flex;
          align-items: center;
          gap: 8px;
          min-width: 0;

          .author {
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
            max-width: 140px;
          }
        }

        .stats {
          display: flex;
          align-items: center;
          gap: 16px;
          flex-shrink: 0;

          span {
            display: flex;
            align-items: center;
            gap: 4px;
          }
        }
      }
    }
  }

  .team-feed-pagination {
    display: flex;
    justify-content: center;
  }

  .side-section {
    background: #fff;
    padding: 25px;
    border-radius: 20px;

    .section-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
    }

    h3 {
      font-size: 16px;
      margin: 0;
      color: #0f172a;
    }
  }

  .mini-stats-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 20px;

    .mini-stat {
      display: flex;
      align-items: center;
      gap: 10px;

      .details {
        .val {
          font-size: 16px;
          font-weight: bold;
          color: #1e293b;
        }

        .label {
          font-size: 11px;
          color: #94a3b8;
        }
      }
    }
  }

  .draft-list {
    .draft-item {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 15px;
      cursor: pointer;

      &:hover .title {
        color: var(--primary-color);
      }

      .draft-img {
        width: 60px;
        height: 45px;
        border-radius: 8px;
        object-fit: cover;
        background: var(--primary-color-light);
      }

      .draft-info {
        flex: 1;
        min-width: 0;

        .title {
          font-size: 13px;
          font-weight: 600;
          color: #334155;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
          max-width: 120px;
        }

        .time {
          font-size: 11px;
          color: #94a3b8;
          margin-top: 4px;
        }
      }
    }
  }

  .quick-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 15px;

    .quick-item {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 8px;
      cursor: pointer;
      padding: 15px;
      border-radius: 12px;
      transition: all 0.3s;

      &:hover {
        background: #f8fafc;
        transform: translateY(-2px);
      }

      .icon {
        padding: 12px;
        border-radius: 10px;

        &.green {
          background: var(--primary-color-light);
          color: var(--primary-color);
        }

        &.blue {
          background: #ebf5fb;
          color: #3498db;
        }

        &.orange {
          background: #fef5e7;
          color: #f39c12;
        }

        &.purple {
          background: #f4ecf7;
          color: #9b59b6;
        }
      }

      span {
        font-size: 12px;
        color: #475569;
      }
    }
  }

  .help-links {
    .help-link {
      display: flex;
      align-items: center;
      gap: 10px;
      font-size: 13px;
      color: #64748b;
      margin-bottom: 15px;
      cursor: pointer;

      &:hover {
        color: var(--primary-color);
      }
    }
  }

  .placeholder-cover {
    display: grid;
    place-items: center;
    color: var(--primary-color);
    font-size: 22px;
    font-weight: 800;
  }

  @media (max-width: 640px) {
    .image-gallery {
      grid-template-columns: repeat(auto-fill, minmax(104px, 104px));

      .gallery-item-shell,
      .gallery-add-card {
        width: 104px;
        min-height: 104px;
      }

      .gallery-add-card {
        border-radius: 16px;

        .add-card-plus {
          width: 48px;
          height: 48px;

          &::before {
            width: 34px;
          }

          &::after {
            height: 34px;
          }
        }
      }
    }

    .team-image-preview-overlay {
      padding: 12px;
    }

    .team-image-preview-dialog {
      width: 100%;
      max-height: 88vh;
      border-radius: 14px;
    }

    .team-image-preview-header {
      padding: 12px 14px;

      h3 {
        font-size: 15px;
      }
    }

    .team-image-preview-stage {
      min-height: 260px;
      padding: 16px 44px;
    }

    .preview-nav-btn {
      width: 36px;
      height: 36px;
    }

    .preview-nav-prev {
      left: 8px;
    }

    .preview-nav-next {
      right: 8px;
    }

    .team-image-preview {
      max-height: calc(88vh - 118px);
    }
  }

  .mt-20 { margin-top: 20px; }
  .mt-30 { margin-top: 30px; }
  .mt-15 { margin-top: 15px; }
  .mb-20 { margin-bottom: 20px; }
  .ml-10 { margin-left: 10px; }
  .mr-10 { margin-right: 10px; }
  .mr-5 { margin-right: 5px; }
  .ml-auto { margin-left: auto; }
  .w-100 { width: 100%; }
}
</style>
