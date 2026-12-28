<template>
  <div class="user-dynamics">
    <p class="mb-4 text-sm text-slate-600">浏览各分队已发布的稿件；个人草稿和审核进度请到“我的投稿”查看。</p>
    <div class="dynamics-layout">
      <div class="dynamics-main">
        <div class="dynamics-card">
          <div ref="tabsContainerRef" class="filter-area flex flex-wrap items-center justify-between gap-4 mb-6 border-b border-gray-100 pb-2">
            <Select :model-value="String(activeCategory)" @update:model-value="value => changeCategory(String(value))">
              <SelectTrigger class="w-[180px] h-9" aria-label="稿件分类"><SelectValue placeholder="全部分类" /></SelectTrigger>
              <SelectContent class="max-h-80">
                <SelectItem value="0">全部分类</SelectItem>
                <SelectItem v-for="category in categories" :key="category.id" :value="String(category.id)">{{ category.category_name }}</SelectItem>
              </SelectContent>
            </Select>
            <div class="flex flex-wrap items-center gap-2.5">
              <Select v-model="sort" @update:model-value="changeSort">
                  <SelectTrigger class="w-[120px] h-9 text-sm bg-white">
                    <SelectValue placeholder="排序方式" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="latest">最新发布</SelectItem>
                    <SelectItem value="hot">热门（按点赞）</SelectItem>
                  </SelectContent>
                </Select>
                <Select v-model="team">
                  <SelectTrigger class="w-[140px] h-9 text-sm bg-white">
                    <SelectValue placeholder="全部分队" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem :value="ALL_TEAMS_VALUE">全部分队</SelectItem>
                    <SelectItem
                      v-for="teamOption in teams"
                      :key="teamOption.id"
                      :value="String(teamOption.id)"
                    >{{ teamOption.team_name }}</SelectItem>
                  </SelectContent>
                </Select>
                <Select v-model="timeRange">
                  <SelectTrigger class="w-[120px] h-9 text-sm bg-white">
                    <SelectValue placeholder="发布时间" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem :value="ALL_TIME_RANGE_VALUE">全部时间</SelectItem>
                    <SelectItem value="week">一周内</SelectItem>
                    <SelectItem value="month">一个月内</SelectItem>
                    <SelectItem value="half_year">半年内</SelectItem>
                    <SelectItem value="year">一年内</SelectItem>
                  </SelectContent>
                </Select>
            </div>
          </div>

          <div v-if="loading && pageNo === 1" class="flex items-center justify-center py-20">
            <Loader2 class="w-8 h-8 animate-spin text-[var(--primary-color)]" />
          </div>
          <template v-else>
            <div v-if="sort === 'hot'" ref="hotFeedHeading" class="mb-3 text-lg font-semibold text-slate-800">热门稿件 · 全部</div>
            <div class="post-grid">
              <div
                v-for="p in posts"
                :key="p.id"
                class="post-item-simple"
                @click="openArticle(p.id)"
              >
                <div v-if="p.cover" class="post-cover-wrap">
                  <img :src="p.cover" class="post-cover" />
                  <Play
                    v-if="p.isVideo"
                    class="play-icon"
                  />
                  <span v-if="p.duration" class="duration">{{ p.duration }}</span>
                </div>
                <div v-else class="post-cover placeholder-cover">{{ p.title.slice(0, 1) }}</div>
                
                <div class="post-info">
                  <div class="title-row">
                    <h4 class="title serif-font">{{ p.title }}</h4>
                    <Badge
                      v-if="p.tags.length"
                      variant="outline"
                      class="border-green-200 bg-green-50 text-green-700 ml-2.5 text-[11px] shrink-0"
                    >{{ p.tags[0] }}</Badge>
                  </div>
                  <p class="summary">{{ p.summary }}</p>
                  
                  <div class="meta">
                    <div class="author-date">
                      <Avatar class="w-5 h-5 shrink-0">
                        <AvatarImage :src="p.avatar" v-if="p.avatar" />
                        <AvatarFallback class="text-[10px]">{{ p.author?.charAt(0) || '?' }}</AvatarFallback>
                      </Avatar>
                      <span class="author">{{ p.author }}</span>
                      <span class="date">{{ p.date }}</span>
                    </div>
                    <div class="stats">
                      <button class="stat-btn" :class="{ 'liked': p.liked }" type="button" @click.stop="toggleLike(p)">
                        <Heart class="w-4 h-4 transition-transform" :class="p.liked ? 'fill-[#f53f3f] text-[#f53f3f]' : 'text-slate-400'" />
                        <span :class="p.liked ? 'text-[#f53f3f]' : ''">{{ p.likes }}</span>
                      </button>
                      <button class="stat-btn" type="button" @click.stop="openArticle(p.id)">
                        <MessageSquare class="w-4 h-4 text-slate-400" />
                        <span>{{ p.comments }}</span>
                      </button>
                      <button class="stat-btn" type="button" @click.stop="handleShare(p)">
                        <Share2 class="w-4 h-4 text-slate-400" />
                        <span>{{ p.shares }}</span>
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="!posts.length && !feedError" class="flex flex-col items-center py-16 text-[#909399]">
              <Inbox class="w-16 h-16 mb-4 opacity-50" />
              <p>暂无动态</p>
            </div>
          </template>

          <div v-if="feedError" class="mt-4 flex flex-wrap items-center justify-center gap-3 text-sm text-amber-700" role="alert"><span>{{ feedError }}</span><Button type="button" variant="outline" size="sm" :disabled="loading" @click="retryFeed">重新加载</Button></div>
          <div ref="loadMoreTrigger" class="flex justify-center py-6 h-12">
            <Loader2 v-if="pageNo > 1 && loading" class="w-6 h-6 animate-spin text-[var(--primary-color)]" />
            <span v-else-if="!hasMore && posts.length" class="text-sm text-slate-400">没有更多动态了</span>
          </div>
        </div>
      </div>

      <div class="dynamics-sidebar">
        <div class="side-section">
          <div class="flex items-center justify-between">
            <h3 class="flex items-center gap-1.5 m-0 text-base font-semibold">🔥 热门稿件</h3>
            <Button
              variant="link"
              size="sm"
              class="p-0 h-auto text-muted-foreground no-underline"
              @click="showHotPosts"
            >在列表查看热门</Button>
          </div>
          <div class="hot-list mt-5">
            <div
              class="hot-item"
              v-for="(h, i) in hotPosts"
              :key="h.id"
              @click="openArticle(h.id)"
            >
              <span class="rank" :class="{ 'top-three': i < 3 }">{{ i + 1 }}</span>
              <div class="info">
                <div class="title">{{ h.title }}</div>
                <div class="meta">
                  <span class="team">{{ h.team }}</span>
                  <span class="likes"><ThumbsUp class="inline w-3 h-3" /> {{ h.likes }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="side-section mt-5">
          <div class="flex items-center justify-between">
            <h3 class="flex items-center gap-1.5 m-0 text-base font-semibold">
              <MessageCircle class="w-4 h-4" /> 最新评论
            </h3>
            <Button
              v-if="latestComments.length"
              variant="link"
              size="sm"
              class="p-0 h-auto text-muted-foreground no-underline"
              @click="$router.push('/web/latest-comments')"
            >查看全部评论</Button>
          </div>
          <div class="comment-list mt-5 relative min-h-[120px]">
            <div v-if="commentLoading" class="flex items-center justify-center py-10">
              <Loader2 class="w-6 h-6 animate-spin text-muted-foreground" />
            </div>
            <template v-else>
              <div
                class="comment-item"
                v-for="comment in visibleLatestComments"
                :key="comment.id"
                @click="openArticle(comment.articleId)"
              >
                <div class="user-row">
                  <Avatar class="w-[26px] h-[26px]">
                    <AvatarImage :src="comment.avatar" />
                    <AvatarFallback class="text-[10px]">{{ comment.teamName?.charAt(0) || '?' }}</AvatarFallback>
                  </Avatar>
                  <span class="name">{{ comment.teamName }} · {{ comment.time }}</span>
                </div>
                  <p class="comment-text mt-2.5">{{ comment.content }}</p>
                  <div class="comment-footer">
                    <span class="article-title">
                      <span v-if="comment.articleTitle">{{ comment.articleTitle }}</span>
                      <span v-else class="text-red-500 italic font-normal">该稿件已删除</span>
                    </span>
                    <span class="heart-box">💗 {{ comment.likes }}</span>
                  </div>
              </div>
              <div
                v-if="!latestComments.length"
                class="flex flex-col items-center py-10 text-[#909399]"
              >
                <Inbox class="w-12 h-12 mb-3 opacity-50" />
                <p class="text-sm">暂无最新评论</p>
              </div>
            </template>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useIntersectionObserver } from '@vueuse/core'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { userContentApi, type ArticleInfo, type CategoryInfo, type LatestCommentInfo, type TeamOptionInfo } from '@/api/content'
import { toast } from '@/lib/toast'

import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'

import {
  Play, ThumbsUp, MessageSquare, Share2, Heart,
  MessageCircle, Loader2, Inbox,
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const ALL_TEAMS_VALUE = 'all'
const ALL_TIME_RANGE_VALUE = 'all'

const team = ref(ALL_TEAMS_VALUE)
const timeRange = ref(ALL_TIME_RANGE_VALUE)
const loading = ref(false)
const pageNo = ref(1)
const pageSize = 10
const hasMore = ref(true)
const loadMoreTrigger = ref<HTMLElement | null>(null)
const sort = ref('latest')
const activeCategory = ref(0)
const hotFeedHeading = ref<HTMLElement | null>(null)
const categories = ref<CategoryInfo[]>([])
const teams = ref<TeamOptionInfo[]>([])
const commentLoading = ref(false)

const tabsContainerRef = ref<HTMLElement | null>(null)

type FeedPost = {
  id: number
  title: string
  summary: string
  author: string
  date: string
  likes: number
  comments: number
  shares: number
  liked: boolean
  tags: string[]
  avatar: string
  cover?: string
  isVideo?: boolean
  duration?: string
}

type LatestComment = {
  id: number
  articleId: number
  articleTitle: string
  teamName: string
  userName: string
  avatar: string
  content: string
  likes: number
  time: string
}

const posts = ref<FeedPost[]>([])
const hotPosts = ref<Array<{ id: number; title: string; team: string; likes: number }>>([])
const latestComments = ref<LatestComment[]>([])
const isStudentPortal = computed(() => userStore.isStudent)

const visibleLatestComments = computed(() => latestComments.value.slice(0, 3))

watch(team, async () => {
  pageNo.value = 1
  hasMore.value = true
  await loadFeed()
})

watch(timeRange, async () => {
  pageNo.value = 1
  hasMore.value = true
  await loadFeed()
})

const formatRelativeTime = (value?: string | null) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 10)
  const diff = Date.now() - date.getTime()
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour
  if (diff < minute) return '刚刚'
  if (diff < hour) return `${Math.floor(diff / minute)}分钟前`
  if (diff < day) return `${Math.floor(diff / hour)}小时前`
  if (diff < 7 * day) return `${Math.floor(diff / day)}天前`
  return `${date.getMonth() + 1}-${String(date.getDate()).padStart(2, '0')}`
}

const toPost = (article: ArticleInfo): FeedPost => ({
  id: article.id,
  title: article.title,
  summary: article.summary || article.content?.replace(/<[^>]*>/g, '').slice(0, 120) || '',
  author: article.team_name || article.author_name || '实习分队',
  date: formatRelativeTime(article.publish_time || article.gmt_create),
  likes: Number(article.like_count || 0),
  comments: Number(article.comment_count || 0),
  shares: Number(article.share_count || 0),
  liked: Boolean(article.liked),
  tags: [article.category_name || '未分类', article.team_name || '分队动态'].filter(Boolean),
  avatar: article.team_avatar_url || article.teamAvatarUrl || article.author_avatar_url || article.authorAvatarUrl || article.avatar_url || article.avatarUrl || '',
  cover: article.cover_url || undefined,
  isVideo: article.type === 2,
})

  const toLatestComment = (comment: LatestCommentInfo): LatestComment => ({
    id: comment.id,
    articleId: comment.article_id,
    articleTitle: comment.article_title || '',
    teamName: comment.team_name || comment.user_name || '实习分队',
  userName: comment.user_name || '匿名用户',
  avatar: comment.avatar_url || '',
  content: comment.content,
  likes: Number(comment.like_count || 0),
  time: formatRelativeTime(comment.gmt_create),
})

const feedError = ref('')
const failedFeedAppend = ref(false)
let feedRequestVersion = 0
const loadFeed = async (append = false) => {
  if (append && loading.value) return
  const requestVersion = ++feedRequestVersion
  const requestedPage = pageNo.value
  loading.value = true
  feedError.value = ''
  try {
    const result = await userContentApi.feed({
      page_no: requestedPage,
      page_size: pageSize,
      category_id: activeCategory.value || undefined,
      team_id: team.value !== ALL_TEAMS_VALUE ? Number(team.value) : undefined,
      sort: sort.value,
      time_range: timeRange.value !== ALL_TIME_RANGE_VALUE ? timeRange.value : undefined,
    })
    if (requestVersion !== feedRequestVersion) return
    const next = result.items.map(toPost)
    posts.value = append ? [...posts.value, ...next] : next
    hasMore.value = next.length >= pageSize
  } catch (error) {
    if (requestVersion !== feedRequestVersion) return
    feedError.value = error instanceof Error ? error.message : '动态加载失败，请重试'
    failedFeedAppend.value = append
    if (append) pageNo.value = Math.max(1, requestedPage - 1)
    else posts.value = []
  } finally {
    if (requestVersion === feedRequestVersion) loading.value = false
  }
}

const retryFeed = () => {
  if (loading.value) return
  if (failedFeedAppend.value) pageNo.value += 1
  void loadFeed(failedFeedAppend.value)
}

const loadHot = async () => {
  const result = await userContentApi.feed({ page_no: 1, page_size: 5, sort: 'hot' })
  hotPosts.value = result.items.map(item => ({
    id: item.id,
    title: item.title,
    team: item.team_name || '-',
    likes: Number(item.like_count || 0),
  }))
}

const showHotPosts = async () => {
  sort.value = 'hot'
  activeCategory.value = 0
  pageNo.value = 1
  hasMore.value = true
  await loadFeed()
  await nextTick()
  hotFeedHeading.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const loadLatestComments = async () => {
  commentLoading.value = true
  try {
    const result = await userContentApi.latestComments({ page_no: 1, page_size: 8 })
    latestComments.value = result.items.map(toLatestComment)
  } finally {
    commentLoading.value = false
  }
}

const changeCategory = async (categoryId: string | number) => {
  activeCategory.value = Number(categoryId)
  pageNo.value = 1
  hasMore.value = true
  await loadFeed()
}

const changeSort = async (value: any) => {
  if (value) {
    sort.value = String(value)
    pageNo.value = 1
    hasMore.value = true
    await loadFeed()
  }
}

const toggleLike = async (post: FeedPost) => {
  if (post.liked) {
    await userContentApi.unlike(post.id)
    post.liked = false
    post.likes = Math.max(post.likes - 1, 0)
    toast.success('已取消点赞')
    return
  }
  await userContentApi.like(post.id)
  post.liked = true
  post.likes += 1
  toast.success('已点赞')
}

const sharePost = async (post: FeedPost) => {
  const url = `${window.location.origin}/web/articles/${post.id}`
  const recordShare = async () => {
    await userContentApi.share(post.id)
    post.shares += 1
  }
  if (navigator.share) {
    try {
      await navigator.share({ title: post.title, text: post.summary, url })
      await recordShare()
      return
    } catch (error) {
      if (error instanceof DOMException && error.name === 'AbortError') return
    }
  }
  if (!navigator.clipboard) {
    toast.info(url)
    return
  }
  await navigator.clipboard.writeText(url)
  await recordShare()
  toast.success('分享链接已复制')
}

const handleShare = async (post: FeedPost) => {
  if (isStudentPortal.value) {
    openArticle(post.id)
    return
  }
  await sharePost(post)
}

const openArticle = (id: number) => {
  void router.push(`/web/articles/${id}`)
}

onMounted(async () => {
  const [categoryOptions, teamOptions] = await Promise.all([
    userContentApi.categories(),
    userContentApi.teamOptions(),
  ])
  categories.value = categoryOptions
  teams.value = teamOptions
  const queryTeamId = Number(route.query.team_id)
  if (Number.isFinite(queryTeamId) && teamOptions.some(item => item.id === queryTeamId)) {
    team.value = String(queryTeamId)
  }
  await Promise.all([loadFeed(), loadHot(), loadLatestComments()])

  useIntersectionObserver(
    loadMoreTrigger,
    ([{ isIntersecting }]) => {
      if (isIntersecting && !loading.value && !feedError.value && hasMore.value && posts.value.length > 0) {
        pageNo.value += 1
        loadFeed(true)
      }
    },
    { threshold: 0.1 }
  )
})
onBeforeUnmount(() => { feedRequestVersion++ })
</script>

<style scoped lang="scss">
@keyframes heart-beat {
  0% { transform: scale(1); }
  50% { transform: scale(1.3); }
  100% { transform: scale(1); }
}

.user-dynamics {
  .dynamics-layout {
    display: flex;
    gap: 30px;
    margin-top: 30px;
  }

  .dynamics-main {
    flex: 1;
    min-width: 0;
  }

  .dynamics-sidebar {
    width: 300px;
    flex-shrink: 0;
    position: sticky;
    top: 80px;
    align-self: flex-start;
  }

  .dynamics-card {
    background: var(--primary-surface-bg);
    padding: 25px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 20px;
    min-height: 500px;
  }

  .filter-area {
    .tabs-list {
        background: #f3f4f6;
        padding: 4px;
        border-radius: 8px;
        display: inline-flex;
        align-items: center;
        flex-wrap: nowrap;
        max-width: 100%;
        overflow-x: visible;
        white-space: nowrap;

        /* Hide scrollbar for a cleaner look */
        &::-webkit-scrollbar {
          display: none;
        }
        -ms-overflow-style: none;
        scrollbar-width: none;

        :deep([data-state="active"]) {
          color: var(--primary-color);
          font-weight: 700;
        }

        :deep([data-state="inactive"]) {
          color: #6b7280;
          font-weight: 600;
        }
      } 
  }

  .post-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    row-gap: 0;
    margin-top: 10px;
  }

  .post-item-simple {
    display: flex;
    min-width: 0;
    gap: 24px;
    padding: 30px 0;
    border-bottom: 1px solid #f0f2f5;
    cursor: pointer;

    &:hover .title { color: var(--primary-color); }

    .post-cover-wrap {
      position: relative;
      flex-shrink: 0;

      .post-cover {
        width: 220px;
        height: 140px;
        border-radius: 12px;
        object-fit: cover;
      }

      .play-icon {
        position: absolute;
        top: 50%;
        left: 50%;
        transform: translate(-50%, -50%);
        color: #fff;
        width: 36px;
        height: 36px;
        filter: drop-shadow(0 2px 6px rgba(0, 0, 0, 0.3));
      }

      .duration {
        position: absolute;
        bottom: 8px;
        right: 8px;
        background: rgba(0, 0, 0, 0.6);
        color: #fff;
        padding: 3px 6px;
        border-radius: 4px;
        font-size: 12px;
      }
    }

    .post-cover {
      width: 220px;
      height: 140px;
      border-radius: 12px;
      object-fit: cover;
      background: var(--primary-color-light);
      flex-shrink: 0;
    }

    .placeholder-cover {
      display: grid;
      place-items: center;
      color: var(--primary-color);
      font-size: 28px;
      font-weight: 800;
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
        gap: 8px;

        .title {
          margin: 0;
          color: #1e293b;
          font-size: 18px;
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
        font-size: 14px;
        line-height: 1.6;
        margin: 10px 0 16px;
      }

      .meta {
        display: flex;
        align-items: center;
        justify-content: space-between;
        flex-wrap: wrap;
        gap: 12px;
        color: #94a3b8;
        font-size: 13px;
        margin-top: auto;
        min-width: 0;

        .author-date {
          display: flex;
          align-items: center;
          gap: 10px;
          min-width: 0;

          .author {
            white-space: nowrap;
            overflow: hidden;
            text-overflow: ellipsis;
            max-width: 120px;
          }
        }

        .stats {
          display: flex;
          align-items: center;
          gap: 18px;
          flex-shrink: 0;

          .stat-btn {
            display: flex;
            align-items: center;
            gap: 5px;
            padding: 0;
            border: 0;
            background: transparent;
            color: #94a3b8;
            cursor: pointer;
            font: inherit;
            font-size: 13px;
            transition: color 0.2s;

            &:hover { color: var(--primary-color); }
            &.liked:hover { color: #f53f3f; }
            &.liked svg { animation: heart-beat 0.45s cubic-bezier(0.175, 0.885, 0.32, 1.275); }
          }
        }
      }
    }
  }

  .side-section { 
    background: var(--primary-surface-bg); 
    padding: 20px; 
    border: 1px solid rgba(var(--primary-color-rgb), 0.12); 
    border-radius: 16px;
    
    .hot-list { 
      .hot-item { 
        display: flex; gap: 10px; margin-bottom: 16px; cursor: pointer; 
        &:last-child { margin-bottom: 0; }
        &:hover .title { color: var(--primary-color); }
        .rank { width: 20px; height: 20px; border-radius: 4px; background: #f0f2f5; display: flex; align-items: center; justify-content: center; font-size: 11px; font-weight: bold; color: #909399; flex-shrink: 0; &.top-three { background: #ff7675; color: #fff; } &:nth-child(2).top-three { background: #fab1a0; } &:nth-child(3).top-three { background: #ffeaa7; color: #d35400; } }
        .info { flex: 1; min-width: 0; .title { font-size: 13px; font-weight: bold; line-height: 1.4; transition: color 0.2s; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; } .meta { display: flex; justify-content: space-between; margin-top: 4px; font-size: 11px; color: #909399; .team { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 120px; } } }
      } 
    }
    
    .comment-list {
      .comment-item {
        padding: 10px 0 12px;
        border-bottom: 1px solid #f0f2f5;
        cursor: pointer;
        &:last-child { border-bottom: none; padding-bottom: 0; }
        &:hover {
          .comment-text, .article-title { color: var(--primary-color); }
        }
        .user-row { display: flex; align-items: center; gap: 8px;
          .name { min-width: 0; font-size: 11px; color: #909399; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
        }
        .comment-text { font-size: 13px; color: #303133; line-height: 1.5; margin: 8px 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; transition: color 0.2s; }
        .comment-footer { display: flex; align-items: center; gap: 8px; justify-content: space-between;
          .article-title { min-width: 0; font-size: 11px; color: #909399; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; transition: color 0.2s; }
          .heart-box { color: #e74c3c; font-size: 11px; white-space: nowrap; flex-shrink: 0; }
        }
      }
    }
  }
}
@media (max-width: 1100px) {
  .user-dynamics .dynamics-layout { flex-direction: column; }
  .user-dynamics .dynamics-main, .user-dynamics .dynamics-sidebar { width: 100%; }
  .user-dynamics .dynamics-sidebar { position: static; }
}
@media (max-width: 600px) {
  .user-dynamics .dynamics-card { padding: 16px; }
  .user-dynamics .post-item-simple { flex-direction: column; gap: 12px; }
  .user-dynamics .post-item-simple .post-cover-wrap .post-cover { width: 100%; height: auto; max-height: 200px; }
}
</style>
