<template>
  <div class="article-collection-page">
    <div class="page-head">
      <div class="head-main">
        <Button variant="ghost" class="back-button" @click="router.push('/web/home')">
          <ArrowLeft class="size-4" />
          返回
        </Button>
        <div>
          <h2>{{ pageTitle }}</h2>
          <p>{{ pageDescription }}</p>
        </div>
      </div>
      <Button variant="outline" :style="{ color: primaryColor, borderColor: primaryColor }" @click="reload">
        刷新
      </Button>
    </div>

    <div v-if="initialLoading" class="flex items-center justify-center py-20">
      <Loader2 class="h-5 w-5 animate-spin text-muted-foreground" />
      <span class="ml-2 text-sm text-muted-foreground">加载中...</span>
    </div>

    <div v-else-if="!articles.length" class="flex flex-col items-center justify-center py-20 text-muted-foreground">
      <Inbox class="mb-3 h-12 w-12 opacity-40" />
      <p class="text-sm">{{ emptyText }}</p>
    </div>

    <div v-else class="article-list">
      <div v-for="article in articles" :key="article.id" class="article-item" @click="openArticle(article.id)">
        <div class="cover">
          <img v-if="article.cover_url" :src="article.cover_url" alt="cover" />
          <span v-else>{{ article.title.slice(0, 1) }}</span>
        </div>
        <div class="main">
          <div class="title-row">
            <h3>{{ article.title }}</h3>
            <Badge variant="secondary">{{ article.category_name || '未分类' }}</Badge>
          </div>
          <p>{{ summaryText(article) }}</p>
          <div class="meta">
            <span>{{ article.team_name || article.author_name || '实习分队' }}</span>
            <span>{{ formatTime(article.publish_time || article.gmt_create) }}</span>
            <span><Eye class="size-3.5" />{{ article.view_count || 0 }}</span>
            <span><ThumbsUp class="size-3.5" />{{ article.like_count || 0 }}</span>
            <span><Share class="size-3.5" />{{ article.share_count || 0 }}</span>
          </div>
        </div>
        <Button v-if="mode === 'favorites'" variant="link" class="h-auto px-0 text-destructive" @click.stop="removeFavorite(article)">
          取消收藏
        </Button>
        <Button v-else-if="mode === 'likes'" variant="link" class="h-auto px-0 text-destructive" @click.stop="removeLike(article)">
          取消点赞
        </Button>
      </div>
    </div>

    <div v-if="!initialLoading && articles.length" class="load-more-state" ref="loadMoreRef">
      <template v-if="loadingMore">
        <Loader2 class="h-4 w-4 animate-spin" />
        <span>加载更多...</span>
      </template>
      <template v-else-if="hasMore">
        <span>继续下滑加载更多</span>
      </template>
      <template v-else>
        <span>已经到底了，共 {{ total }} 条</span>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/store/theme'
import { userContentApi, type ArticleInfo, type PageResult } from '@/api/content'
import { toast } from '@/lib/toast'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { ArrowLeft, Eye, ThumbsUp, Share, Loader2, Inbox } from 'lucide-vue-next'

type ListMode = 'favorites' | 'likes' | 'history'

const route = useRoute()
const router = useRouter()
const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)

const initialLoading = ref(false)
const loadingMore = ref(false)
const articles = ref<ArticleInfo[]>([])
const pageNo = ref(1)
const pageSize = 10
const total = ref(0)
const loadMoreRef = ref<HTMLElement | null>(null)
let observer: IntersectionObserver | null = null

const mode = computed<ListMode>(() => route.meta.collectionMode as ListMode || 'favorites')
const hasMore = computed(() => articles.value.length < total.value)

const pageTitle = computed(() => {
  if (mode.value === 'likes') return '我的点赞'
  if (mode.value === 'history') return '浏览历史'
  return '我的收藏'
})

const pageDescription = computed(() => {
  if (mode.value === 'likes') return '这里展示当前账号点赞过的稿件。'
  if (mode.value === 'history') return '这里展示当前账号浏览过的稿件。'
  return '这里展示当前账号收藏过的已发布稿件。'
})

const emptyText = computed(() => {
  if (mode.value === 'likes') return '暂无点赞稿件'
  if (mode.value === 'history') return '暂无浏览历史'
  return '暂无收藏稿件'
})

const queryMap: Record<ListMode, (params: Record<string, unknown>) => Promise<PageResult<ArticleInfo>>> = {
  favorites: userContentApi.favorites,
  likes: userContentApi.likes,
  history: userContentApi.history,
}

const loadArticles = async (reset = false) => {
  if (initialLoading.value || loadingMore.value) return
  if (!reset && !hasMore.value) return

  if (reset) {
    pageNo.value = 1
    total.value = 0
    articles.value = []
    initialLoading.value = true
  } else {
    loadingMore.value = true
  }

  try {
    const result = await queryMap[mode.value]({
      page_no: pageNo.value,
      page_size: pageSize,
    })
    const nextItems = result.items || []
    articles.value = reset ? nextItems : mergeArticles(articles.value, nextItems)
    total.value = Number(result.total || 0)
    if (nextItems.length > 0) {
      pageNo.value += 1
    }
  } finally {
    initialLoading.value = false
    loadingMore.value = false
  }
}

const reload = async () => {
  await loadArticles(true)
}

const openArticle = (id: number) => {
  void router.push(`/web/articles/${id}`)
}

const removeFavorite = async (article: ArticleInfo) => {
  await userContentApi.unfavorite(article.id)
  removeLocal(article.id)
  toast.success('已取消收藏')
}

const removeLike = async (article: ArticleInfo) => {
  await userContentApi.unlike(article.id)
  removeLocal(article.id)
  toast.success('已取消点赞')
}

const removeLocal = (id: number) => {
  articles.value = articles.value.filter(item => item.id !== id)
  total.value = Math.max(total.value - 1, 0)
}

const mergeArticles = (current: ArticleInfo[], next: ArticleInfo[]) => {
  const existing = new Set(current.map(item => item.id))
  return [...current, ...next.filter(item => !existing.has(item.id))]
}

const summaryText = (article: ArticleInfo) => {
  const raw = article.summary || article.content || ''
  return raw.replace(/<[^>]*>/g, '').slice(0, 140) || '暂无摘要'
}

const formatTime = (value?: string | null) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 10)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

const setupObserver = () => {
  observer?.disconnect()
  if (!loadMoreRef.value) return
  observer = new IntersectionObserver(entries => {
    if (entries.some(entry => entry.isIntersecting)) {
      void loadArticles(false)
    }
  }, {
    rootMargin: '180px 0px',
  })
  observer.observe(loadMoreRef.value)
}

watch(mode, () => {
  void reload()
})

watch(loadMoreRef, async () => {
  await nextTick()
  setupObserver()
})

watch(hasMore, async () => {
  await nextTick()
  setupObserver()
})

onMounted(async () => {
  await loadArticles(true)
  await nextTick()
  setupObserver()
})

onBeforeUnmount(() => {
  observer?.disconnect()
})
</script>

<style scoped lang="scss">
.article-collection-page {
  .page-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    margin-bottom: 24px;
    padding: 26px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 16px;
    background: var(--primary-surface-bg);

    .head-main {
      display: flex;
      align-items: center;
      gap: 16px;
      min-width: 0;
    }

    .back-button {
      height: 36px;
      gap: 7px;
      color: #64748b;
      white-space: nowrap;

      &:hover {
        color: var(--primary-color);
      }
    }

    h2 {
      margin: 0;
      color: #0f172a;
      font-size: 24px;
    }

    p {
      margin: 8px 0 0;
      color: #64748b;
      font-size: 13px;
    }
  }

  .article-list {
    min-height: 180px;
  }

  .article-item {
    display: flex;
    align-items: center;
    gap: 18px;
    margin-bottom: 16px;
    padding: 18px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.1);
    border-radius: 14px;
    background: var(--primary-surface-bg);
    cursor: pointer;
    transition: border-color 0.2s, box-shadow 0.2s;

    &:hover {
      border-color: rgba(var(--primary-color-rgb), 0.28);
      box-shadow: 0 12px 28px var(--primary-color-shadow);
    }
  }

  .cover {
    display: grid;
    flex: 0 0 132px;
    width: 132px;
    height: 88px;
    place-items: center;
    overflow: hidden;
    border-radius: 10px;
    background: linear-gradient(135deg, var(--primary-color-light), var(--primary-color-soft));
    color: var(--primary-color);
    font-size: 28px;
    font-weight: 800;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }

  .main {
    min-width: 0;
    flex: 1;

    .title-row {
      display: flex;
      align-items: center;
      gap: 12px;
    }

    h3 {
      margin: 0;
      overflow: hidden;
      color: #0f172a;
      font-size: 16px;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    p {
      margin: 10px 0;
      color: #64748b;
      font-size: 13px;
      line-height: 1.6;
    }
  }

  .meta {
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

  .load-more-state {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    margin-top: 16px;
    padding: 16px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.1);
    border-radius: 14px;
    background: #fff;
    color: #94a3b8;
    font-size: 13px;
  }
}
</style>
