<template>
  <div class="public-profile animate-fade-in-up">
    <div class="profile-hero">
      <Button variant="ghost" size="icon-sm" class="back-btn" @click="router.back()">
        <ArrowLeft class="w-4 h-4" />
      </Button>
      <Avatar class="profile-avatar">
        <AvatarImage :src="profile?.avatar_url || ''" />
        <AvatarFallback>{{ displayName.slice(0, 1) }}</AvatarFallback>
      </Avatar>
      <div class="profile-main">
        <div class="name-row">
          <h2>{{ displayName }}</h2>
          <Badge variant="secondary">{{ profile?.role_name || '用户' }}</Badge>
        </div>
        <div class="meta-row">
          <button v-if="profile?.team_id" type="button" class="meta-link" @click="openTeamHome(profile.team_id)">
            <Users class="w-4 h-4" />
            {{ profile.team_name || '所属分队' }}
          </button>
          <span v-else>
            <Users class="w-4 h-4" />
            未绑定分队
          </span>
          <span>
            <MapPin class="w-4 h-4" />
            {{ profile?.region_name || '未设置地区' }}
          </span>
          <span>
            <UserRound class="w-4 h-4" />
            {{ profile?.username || '-' }}
          </span>
        </div>
      </div>
    </div>

    <div class="stats-row">
      <div v-for="item in stats" :key="item.label" class="stat-item">
        <component :is="item.icon" class="stat-icon" :style="{ color: item.color, background: item.bg }" />
        <div>
          <strong>{{ item.value }}</strong>
          <span>{{ item.label }}</span>
        </div>
      </div>
    </div>

    <Card class="article-panel">
      <div class="panel-header">
        <div>
          <h3>公开稿件</h3>
          <p>{{ displayName }} 已发布或审核通过的内容</p>
        </div>
        <Button variant="outline" size="sm" :disabled="loading" @click="loadArticles">
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': loading }" />
          刷新
        </Button>
      </div>

      <div v-if="loading" class="loading-state">
        <Loader2 class="w-7 h-7 animate-spin" />
      </div>
      <template v-else>
        <div v-for="article in articles" :key="article.id" class="article-row" @click="openArticle(article.id)">
          <img v-if="article.cover_url" :src="article.cover_url" :alt="article.title" class="article-cover" />
          <div v-else class="article-cover placeholder-cover">{{ article.title.slice(0, 1) }}</div>
          <div class="article-main">
            <div class="title-line">
              <h4>{{ article.title }}</h4>
              <Badge variant="outline">{{ article.category_name || '未分类' }}</Badge>
            </div>
            <p>{{ article.summary || stripHtml(article.content).slice(0, 96) || '暂无摘要' }}</p>
            <div class="article-meta">
              <span>{{ formatTime(article.publish_time || article.gmt_create) }}</span>
              <span><Eye class="w-3.5 h-3.5" />{{ article.view_count || 0 }}</span>
              <span><ThumbsUp class="w-3.5 h-3.5" />{{ article.like_count || 0 }}</span>
              <span><MessageSquare class="w-3.5 h-3.5" />{{ article.comment_count || 0 }}</span>
            </div>
          </div>
        </div>
        <div v-if="!articles.length" class="empty-state">
          <Inbox class="w-12 h-12" />
          <p>暂无公开稿件</p>
        </div>
      </template>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { userContentApi, type ArticleInfo, type UserProfileInfo } from '@/api/content'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card } from '@/components/ui/card'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import {
  ArrowLeft,
  Eye,
  FileText,
  Heart,
  Inbox,
  Loader2,
  MapPin,
  MessageSquare,
  RefreshCw,
  ThumbsUp,
  UserRound,
  Users,
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const profile = ref<UserProfileInfo | null>(null)
const articles = ref<ArticleInfo[]>([])
const loading = ref(false)

const userId = computed(() => Number(route.params.id))
const displayName = computed(() => profile.value?.nickname || profile.value?.username || '支教用户')

const stats = computed<Array<{ label: string; value: string; icon: Component; color: string; bg: string }>>(() => {
  const likes = articles.value.reduce((sum, item) => sum + Number(item.like_count || 0), 0)
  const views = articles.value.reduce((sum, item) => sum + Number(item.view_count || 0), 0)
  return [
    { label: '公开稿件', value: String(articles.value.length), icon: markRaw(FileText), color: '#18c75a', bg: '#eafff1' },
    { label: '累计阅读', value: String(views), icon: markRaw(Eye), color: '#2389ff', bg: '#edf7ff' },
    { label: '获赞总数', value: String(likes), icon: markRaw(Heart), color: '#ff445a', bg: '#fff0f2' },
  ]
})

const loadProfile = async () => {
  if (!Number.isFinite(userId.value) || userId.value <= 0) return
  profile.value = await userContentApi.profileById(userId.value)
}

const loadArticles = async () => {
  if (!Number.isFinite(userId.value) || userId.value <= 0) return
  loading.value = true
  try {
    const allArticles: ArticleInfo[] = []
    const requestPageSize = 50
    let currentPage = 1
    let totalPages = 1

    while (currentPage <= totalPages) {
      const page = await userContentApi.feed({
        page_no: currentPage,
        page_size: requestPageSize,
        author_id: userId.value,
        sort: 'latest',
        time_range: 'all',
      })
      const pageItems = page.items || []
      allArticles.push(...pageItems)
      totalPages = Math.max(1, Math.ceil(Number(page.total || 0) / requestPageSize))
      if (pageItems.length === 0) break
      currentPage += 1
    }

    articles.value = allArticles
  } finally {
    loading.value = false
  }
}

const stripHtml = (value?: string | null) => String(value || '').replace(/<[^>]*>/g, '').replace(/&nbsp;/g, ' ').trim()

const formatTime = (value?: string | null) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 10)
  const pad = (num: number) => String(num).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

const openArticle = (articleId: number) => {
  void router.push(`/web/articles/${articleId}`)
}

const openTeamHome = (teamId?: number | null) => {
  if (!teamId) return
  void router.push(`/web/teams/${teamId}`)
}

onMounted(async () => {
  await Promise.all([loadProfile(), loadArticles()])
})
</script>

<style scoped lang="scss">
.public-profile {
  display: grid;
  gap: 22px;

  .profile-hero {
    position: relative;
    display: flex;
    align-items: center;
    gap: 24px;
    min-height: 190px;
    padding: 34px 38px;
    overflow: hidden;
    border: 1px solid rgba(var(--primary-color-rgb), 0.14);
    border-radius: 20px;
    background: linear-gradient(112deg, #f8fffb 0%, #fff 58%, #f4fbff 100%);
  }

  .back-btn {
    position: absolute;
    top: 18px;
    left: 18px;
  }

  .profile-avatar {
    width: 104px;
    height: 104px;
    flex: 0 0 104px;
    border: 4px solid #fff;
    box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
  }

  .profile-main {
    min-width: 0;
  }

  .name-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;

    h2 {
      margin: 0;
      color: #0f172a;
      font-size: 30px;
      font-weight: 800;
      line-height: 1.2;
    }
  }

  .meta-row {
    display: flex;
    flex-wrap: wrap;
    gap: 16px 22px;
    margin-top: 18px;
    color: #64748b;
    font-size: 14px;

    span,
    .meta-link {
      display: inline-flex;
      align-items: center;
      gap: 7px;
      min-width: 0;
    }

    .meta-link {
      border: 0;
      background: transparent;
      color: var(--primary-color);
      cursor: pointer;
      font: inherit;
      font-weight: 700;
      padding: 0;
    }
  }

  .stats-row {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
  }

  .stat-item {
    display: flex;
    align-items: center;
    gap: 16px;
    min-width: 0;
    padding: 22px 24px;
    border: 1px solid #eef2f4;
    border-radius: 16px;
    background: #fff;

    .stat-icon {
      width: 54px;
      height: 54px;
      padding: 14px;
      border-radius: 16px;
      box-sizing: border-box;
      flex: 0 0 54px;
    }

    strong,
    span {
      display: block;
    }

    strong {
      color: #111827;
      font-size: 24px;
      line-height: 1;
    }

    span {
      margin-top: 8px;
      color: #64748b;
      font-size: 13px;
    }
  }

  .article-panel {
    padding: 26px 30px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 18px;
    box-shadow: none;
  }

  .panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 18px;
    padding-bottom: 18px;
    border-bottom: 1px solid #f0f2f5;

    h3 {
      margin: 0;
      color: #0f172a;
      font-size: 18px;
      font-weight: 800;
    }

    p {
      margin: 6px 0 0;
      color: #94a3b8;
      font-size: 13px;
    }
  }

  .article-row {
    display: flex;
    gap: 18px;
    padding: 22px 0;
    border-bottom: 1px solid #f3f5f7;
    cursor: pointer;

    &:last-child {
      border-bottom: 0;
    }

    &:hover h4 {
      color: var(--primary-color);
    }
  }

  .article-cover {
    width: 154px;
    height: 104px;
    border-radius: 10px;
    object-fit: cover;
    flex: 0 0 154px;
  }

  .placeholder-cover {
    display: grid;
    place-items: center;
    background: #eefbf2;
    color: var(--primary-color);
    font-size: 28px;
    font-weight: 800;
  }

  .article-main {
    min-width: 0;
    flex: 1;
  }

  .title-line {
    display: flex;
    align-items: center;
    gap: 10px;

    h4 {
      min-width: 0;
      margin: 0;
      overflow: hidden;
      color: #1e293b;
      font-size: 17px;
      font-weight: 800;
      text-overflow: ellipsis;
      white-space: nowrap;
      transition: color 0.2s;
    }
  }

  .article-main p {
    display: -webkit-box;
    margin: 10px 0 16px;
    overflow: hidden;
    color: #64748b;
    font-size: 13px;
    line-height: 1.6;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  .article-meta {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
    color: #94a3b8;
    font-size: 12px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 4px;
    }
  }

  .loading-state,
  .empty-state {
    display: grid;
    place-items: center;
    gap: 10px;
    min-height: 180px;
    color: #94a3b8;
    text-align: center;
  }

  @media (max-width: 820px) {
    .profile-hero {
      align-items: flex-start;
      padding: 54px 24px 28px;
    }

    .stats-row {
      grid-template-columns: 1fr;
    }

    .article-row {
      flex-direction: column;
    }

    .article-cover {
      width: 100%;
      height: 180px;
      flex-basis: auto;
    }
  }
}
</style>
