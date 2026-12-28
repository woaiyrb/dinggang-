<template>
  <div class="article-detail">
    <div class="page-heading">
      <Button variant="ghost" size="icon-sm" @click="router.back()">
        <ArrowLeft class="w-4 h-4" />
      </Button>
      <h2>投稿详情</h2>
    </div>

    <div class="detail-layout">
      <div v-if="loading" class="article-main loading-state">
        <Loader2 class="w-8 h-8 animate-spin text-primary" />
      </div>

      <template v-else-if="article">
        <article class="article-main">
          <div v-if="article.cover_url" class="article-cover">
            <img :src="article.cover_url" :alt="article.title" />
          </div>

          <header class="article-header">
            <div class="header-main">
              <div class="article-copy">
                <div class="article-tags">
                  <Badge variant="secondary">{{ article.category_name || '未分类' }}</Badge>
                  <Badge v-if="article.type === 2" variant="outline">视频稿件</Badge>
                </div>
                <h1>{{ article.title }}</h1>
                <p v-if="article.summary" class="summary">{{ article.summary }}</p>
                <div class="meta-row" title="包含平台内与公众号文章阅读数据">
                  <span v-if="article.team_name || article.author_name">{{ article.team_name || article.author_name }}</span>
                  <span>{{ formatDate(article.publish_time || article.gmt_create) }}</span>
                  <span><Eye class="w-3.5 h-3.5" />{{ article.view_count || 0 }}</span>
                  <span><ThumbsUp class="w-3.5 h-3.5" />{{ likeCount }}</span>
                  <span><MessageSquare class="w-3.5 h-3.5" />{{ article.comment_count || 0 }}</span>
                  <span><Share2 class="w-3.5 h-3.5" />{{ shareCount }}</span>
                </div>
              </div>

              <button
                v-if="article.author_name || article.authorName"
                class="author-panel"
                type="button"
                :disabled="!articleAuthorId"
                @click="openAuthorProfile"
              >
                <span class="author-badge">原创作者</span>
                <Avatar class="author-avatar">
                  <AvatarImage :src="authorAvatar" />
                  <AvatarFallback>{{ authorName.slice(0, 1) }}</AvatarFallback>
                </Avatar>
                <span class="author-text">
                  <strong>{{ authorName }}</strong>
                  <small v-if="authorRoleName || authorTeamName">{{ [authorRoleName, authorTeamName].filter(Boolean).join(' · ') }}</small>
                </span>
              </button>
            </div>
          </header>

          <video
            v-if="article.type === 2 && article.video_url"
            class="article-video"
            :src="article.video_url"
            controls
          />

          <div
            ref="annotationLayerRef"
            class="article-content-stage"
            @mousemove="handleAnnotationPointerMove"
            @mouseleave="hideAnnotationTooltip"
          >
            <section
              ref="contentRef"
              class="article-content"
              :class="{ preview: isStudentPreview }"
              @mouseup="captureAnnotationSelection"
              v-html="annotatedContent"
            ></section>

            <div
              v-if="annotationTooltip.visible && annotationTooltip.items.length"
              ref="annotationTooltipRef"
              class="annotation-tooltip"
              :class="annotationTooltip.placement"
              :style="{ left: `${annotationTooltip.left}px`, top: `${annotationTooltip.top}px` }"
              @mouseenter="handleTooltipEnter"
              @mouseleave="handleTooltipLeave"
            >
              <div
                v-for="item in annotationTooltip.items"
                :key="item.id"
                class="annotation-tooltip-card"
              >
                <div class="annotation-tooltip-quote">“{{ getAnnotationQuote(item) }}”</div>
                <p class="annotation-tooltip-content">{{ item.content }}</p>
                <div class="annotation-tooltip-meta">
                  <span>{{ getAnnotationUserName(item) }}</span>
                  <span>{{ formatDate(item.gmt_create || item.gmtCreate) }}</span>
                </div>
                <div v-if="canDeleteAnnotation(item)" class="annotation-tooltip-actions">
                  <Button
                    variant="ghost"
                    size="sm"
                    :disabled="isDeletingAnnotation(item.id)"
                    @click.stop="deleteAnnotation(item)"
                  >
                    <Loader2 v-if="isDeletingAnnotation(item.id)" class="w-4 h-4 animate-spin mr-1" />
                    删除
                  </Button>
                </div>
              </div>
            </div>
          </div>

          <section v-if="canAnnotate" class="annotation-panel">
            <div class="annotation-panel-head">
              <div>
                <h3>划线评论</h3>
                <p>已发表评论会在鼠标移到划线内容时显示。</p>
              </div>
              <span>{{ annotations.length }}</span>
            </div>

            <div v-if="annotationDraft.quoteText" class="annotation-composer">
              <div class="annotation-quote">“{{ annotationDraft.quoteText }}”</div>
              <textarea
                v-model="annotationText"
                rows="3"
                maxlength="1000"
                placeholder="针对划线内容写下评论"
              />
              <div class="annotation-actions">
                <span>{{ annotationText.length }}/1000</span>
                <div>
                  <Button variant="outline" size="sm" @click="clearAnnotationDraft">取消</Button>
                  <Button size="sm" :disabled="annotationSubmitting || !annotationText.trim()" @click="submitAnnotation">
                    <Loader2 v-if="annotationSubmitting" class="w-4 h-4 animate-spin mr-1" />
                    提交划线评论
                  </Button>
                </div>
              </div>
            </div>

            <div v-else-if="annotationLoading" class="annotation-empty">加载中...</div>
            <div v-else class="annotation-empty">选中文章正文后可以添加划线评论。</div>
          </section>

          <section v-if="isStudentPreview" class="wechat-read-gate">
            <div>
              <strong>继续阅读全文</strong>
              <p>学生端仅展示推文部分内容，完整阅读、评论、留言和转发请前往微信公众号原文。</p>
            </div>
            <Button class="wechat-read-btn" @click="openWechatArticle">
              <ExternalLink class="w-4 h-4 mr-1" />
              继续阅读公众号原文
            </Button>
          </section>

          <section v-if="!isStudentPreview && imageAssets.length" class="asset-gallery">
            <img
              v-for="asset in imageAssets"
              :key="asset.id"
              :src="asset.url"
              :alt="asset.file_name || article.title"
            />
          </section>

          <section v-if="!isStudentPreview && wechatArticleUrl" class="flex justify-center mt-6">
            <Button variant="outline" class="wechat-read-btn" @click="openWechatArticle">
              <ExternalLink class="w-4 h-4 mr-1" />
              阅读微信公众号原文
            </Button>
          </section>

          <section
            v-if="canUsePlatformInteractions"
            class="interaction-actions flex justify-center gap-8 py-10 mt-4 border-t border-slate-100 dark:border-slate-800 mx-6 md:mx-14"
          >
            <button
              class="flex flex-col items-center gap-2 bg-transparent border-none shadow-none outline-none transition-colors"
              :class="liked ? 'text-primary' : 'text-slate-500 hover:text-primary'"
              type="button"
              @click="toggleLike"
            >
              <div
                class="w-14 h-14 rounded-full flex items-center justify-center transition-all duration-200"
                :class="liked ? 'bg-primary/10 scale-105' : 'bg-slate-100 dark:bg-slate-800 hover:bg-primary/10'"
              >
                <ThumbsUp class="w-6 h-6" />
              </div>
              <span class="text-sm font-medium">{{ liked ? '已点赞' : '点赞' }} {{ likeCount > 0 ? likeCount : '' }}</span>
            </button>

            <button
              class="flex flex-col items-center gap-2 bg-transparent border-none shadow-none outline-none transition-colors"
              :class="favorited ? 'text-primary' : 'text-slate-500 hover:text-primary'"
              type="button"
              @click="toggleFavorite"
            >
              <div
                class="w-14 h-14 rounded-full flex items-center justify-center transition-all duration-200"
                :class="favorited ? 'bg-primary/10 scale-105' : 'bg-slate-100 dark:bg-slate-800 hover:bg-primary/10'"
              >
                <Star class="w-6 h-6" />
              </div>
              <span class="text-sm font-medium">{{ favorited ? '已收藏' : '收藏' }} {{ favoriteCount > 0 ? favoriteCount : '' }}</span>
            </button>

            <button
              class="flex flex-col items-center gap-2 bg-transparent border-none shadow-none outline-none text-slate-500 hover:text-primary transition-colors"
              type="button"
              @click="shareArticle"
            >
              <div class="w-14 h-14 rounded-full bg-slate-100 dark:bg-slate-800 hover:bg-primary/10 flex items-center justify-center transition-all duration-200">
                <Share2 class="w-6 h-6" />
              </div>
              <span class="text-sm font-medium">分享 {{ shareCount > 0 ? shareCount : '' }}</span>
            </button>
          </section>

          <section v-if="canUsePlatformInteractions" class="comments-section px-6 md:px-14 pb-14">
            <h3 class="text-lg font-bold mb-6 text-slate-800 dark:text-slate-100">评论 ({{ comments.length }})</h3>

            <div class="comment-input-area mb-8 flex gap-4">
              <Avatar :size="'sm'" class="shrink-0 mt-1">
                <AvatarFallback>我</AvatarFallback>
              </Avatar>
              <div class="flex-1">
                <textarea
                  v-model="commentText"
                  :rows="3"
                  maxlength="1000"
                  placeholder="写下你的评论，提交后需审核展示"
                  class="flex w-full rounded-md border border-input bg-background px-4 py-3 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50 resize-none transition-shadow"
                />
                <div class="flex justify-between items-center mt-3">
                  <span class="text-xs text-muted-foreground">{{ commentText.length }}/1000</span>
                  <Button
                    variant="default"
                    :disabled="commentSubmitting || commentText.trim().length === 0"
                    @click="submitComment"
                  >
                    <Loader2 v-if="commentSubmitting" class="w-4 h-4 animate-spin mr-1" />
                    发表评论
                  </Button>
                </div>
              </div>
            </div>

            <div class="comment-list">
              <template v-if="commentLoading">
                <div class="flex justify-center py-8">
                  <Loader2 class="w-6 h-6 animate-spin text-muted-foreground" />
                </div>
              </template>
              <template v-else-if="comments.length">
                <div
                  v-for="comment in comments"
                  :key="comment.id"
                  class="comment-item flex gap-4 py-5 border-b border-slate-100 dark:border-slate-800 last:border-0"
                >
                  <Avatar :size="'sm'" class="shrink-0 mt-1">
                    <AvatarImage :src="comment.avatar_url || ''" />
                    <AvatarFallback>{{ (comment.user_name || '匿')[0] }}</AvatarFallback>
                  </Avatar>
                  <div class="comment-body flex-1">
                    <div class="flex justify-between items-center mb-1">
                      <strong class="text-sm font-semibold text-slate-700 dark:text-slate-300">
                        {{ comment.user_name || '匿名用户' }}
                      </strong>
                      <span class="text-xs text-muted-foreground">{{ formatDate(comment.gmt_create) }}</span>
                    </div>
                    <p class="text-sm text-slate-600 dark:text-slate-400 mt-1 whitespace-pre-wrap leading-relaxed">
                      {{ comment.content }}
                    </p>
                  </div>
                </div>
              </template>
              <div v-else class="flex flex-col items-center justify-center py-10 text-center bg-slate-50 dark:bg-slate-900/50 rounded-xl">
                <MessageSquare class="w-10 h-10 text-muted-foreground/40 mb-3" />
                <p class="text-sm text-muted-foreground">暂无已展示评论，快来抢沙发。</p>
              </div>
            </div>
          </section>
        </article>
      </template>

      <div v-else class="article-main empty-state">
        <FileText class="w-14 h-14 text-muted-foreground mb-3" />
        <p class="text-muted-foreground">投稿不存在或暂不可查看。</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { userContentApi, type ArticleAnnotationInfo, type ArticleInfo, type CommentInfo } from '@/api/content'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Avatar, AvatarImage, AvatarFallback } from '@/components/ui/avatar'
import {
  ArrowLeft,
  Eye,
  ThumbsUp,
  MessageSquare,
  Share2,
  Star,
  Loader2,
  FileText,
  ExternalLink,
} from 'lucide-vue-next'
import {
  buildAnnotatedHtml,
  getAnnotationQuote,
  getAnnotationUserName,
  resolveSelectionDraft,
} from '@/utils/articleAnnotations'
import { fixXiumiImagesHtml } from '@/utils/xiumiImage'

type AnnotationDraft = {
  quoteText: string
  startOffset: number | null
  endOffset: number | null
}

type AnnotationTooltipState = {
  visible: boolean
  left: number
  top: number
  placement: 'top' | 'bottom'
  items: ArticleAnnotationInfo[]
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const commentLoading = ref(false)
const commentSubmitting = ref(false)
const annotationLoading = ref(false)
const annotationSubmitting = ref(false)
const article = ref<ArticleInfo | null>(null)
const comments = ref<CommentInfo[]>([])
const annotations = ref<ArticleAnnotationInfo[]>([])
const commentText = ref('')
const annotationText = ref('')
const liked = ref(false)
const favorited = ref(false)
const likeCount = ref(0)
const favoriteCount = ref(0)
const shareCount = ref(0)
const contentRef = ref<HTMLElement | null>(null)
const annotationLayerRef = ref<HTMLElement | null>(null)
const annotationTooltipRef = ref<HTMLElement | null>(null)
const deletingAnnotationIds = ref<number[]>([])
const annotationDraft = ref<AnnotationDraft>({
  quoteText: '',
  startOffset: null,
  endOffset: null,
})
const annotationTooltip = ref<AnnotationTooltipState>({
  visible: false,
  left: 0,
  top: 0,
  placement: 'top',
  items: [],
})
let tooltipHideTimer: number | null = null

const articleId = computed(() => Number(route.params.id))
const currentUserId = computed(() => userStore.identity?.id ?? null)
const isPublishedArticle = computed(() => article.value?.status === 7)
const isStudentPreview = computed(() => Boolean(article.value && isPublishedArticle.value && userStore.isStudent && wechatArticleUrl.value))
const canUsePlatformInteractions = computed(() => Boolean(article.value && isPublishedArticle.value && !isStudentPreview.value))
const canAnnotate = computed(() => Boolean(article.value && !isStudentPreview.value && (isPublishedArticle.value || article.value?.status === 6)))
const wechatArticleUrl = computed(() => {
  const item = article.value
  const link = item?.wechat_article_url?.trim()
    || item?.wechatArticleUrl?.trim()
    || item?.official_article_url?.trim()
    || item?.officialArticleUrl?.trim()
    || item?.external_url?.trim()
    || item?.externalUrl?.trim()
    || item?.source_url?.trim()
    || item?.sourceUrl?.trim()
    || item?.original_url?.trim()
    || item?.originalUrl?.trim()
    || item?.publish_url?.trim()
    || item?.publishUrl?.trim()
    || item?.mp_url?.trim()
    || item?.mpUrl?.trim()
    || ''
  try {
    const url = new URL(link)
    return ['https:', 'http:'].includes(url.protocol) ? url.href : ''
  } catch { return '' }
})
const displayContent = computed(() => {
  const content = fixXiumiImagesHtml(article.value?.content || '<p>暂无正文内容</p>')
  if (!isStudentPreview.value) return content
  return buildPreviewHtml(content)
})
const annotatedContent = computed(() => buildAnnotatedHtml(displayContent.value, annotations.value))
const imageAssets = computed(() => {
  const htmlContent = article.value?.content || ''
  return (article.value?.assets || []).filter(asset => asset.asset_type === 1 && asset.url && !htmlContent.includes(asset.url))
})
const authorName = computed(() =>
  article.value?.author_name?.trim()
  || article.value?.authorName?.trim()
  || '匿名作者',
)
const articleAuthorId = computed(() => article.value?.author_id ?? article.value?.authorId ?? null)
const authorAvatar = computed(() =>
  article.value?.avatar_url
  || article.value?.avatarUrl
  || article.value?.author_avatar_url
  || article.value?.authorAvatarUrl
  || '',
)
const authorRoleName = computed(() =>
  article.value?.role_name?.trim()
  || article.value?.roleName?.trim()
  || '',
)
const authorTeamName = computed(() =>
  article.value?.team_name?.trim()
  || article.value?.teamName?.trim()
  || '',
)

const buildPreviewHtml = (html: string) => {
  const container = document.createElement('div')
  container.innerHTML = html
  const blocks = Array.from(container.children)
  if (blocks.length > 0) {
    container.innerHTML = ''
    blocks.slice(0, 3).forEach((node) => container.appendChild(node.cloneNode(true)))
    return container.innerHTML || html
  }

  const text = container.textContent?.trim() || html.replace(/<[^>]*>/g, '').trim()
  return `<p>${text.slice(0, 220)}${text.length > 220 ? '...' : ''}</p>`
}

const formatDate = (value?: string | null) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.slice(0, 16)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

const clearTooltipHideTimer = () => {
  if (tooltipHideTimer != null) {
    window.clearTimeout(tooltipHideTimer)
    tooltipHideTimer = null
  }
}

const scheduleHideTooltip = (delay = 140) => {
  clearTooltipHideTimer()
  tooltipHideTimer = window.setTimeout(() => {
    hideAnnotationTooltip()
  }, delay)
}

const hideAnnotationTooltip = () => {
  clearTooltipHideTimer()
  annotationTooltip.value = {
    visible: false,
    left: 0,
    top: 0,
    placement: 'top',
    items: [],
  }
}

const handleTooltipEnter = () => {
  clearTooltipHideTimer()
}

const handleTooltipLeave = () => {
  hideAnnotationTooltip()
}

const getAnnotationByIds = (ids: number[]) =>
  ids
    .map(id => annotations.value.find(item => item.id === id))
    .filter((item): item is ArticleAnnotationInfo => Boolean(item))

const updateAnnotationTooltip = async (anchor: HTMLElement, items: ArticleAnnotationInfo[]) => {
  if (!annotationLayerRef.value || !items.length) {
    hideAnnotationTooltip()
    return
  }

  const layerRect = annotationLayerRef.value.getBoundingClientRect()
  const anchorRect = anchor.getBoundingClientRect()
  const centerLeft = anchorRect.left - layerRect.left + (anchorRect.width / 2)
  const top = anchorRect.top - layerRect.top - 8

  annotationTooltip.value = {
    visible: true,
    left: centerLeft,
    top,
    placement: 'top',
    items,
  }

  await nextTick()

  const tooltipEl = annotationTooltipRef.value
  if (!tooltipEl || !annotationLayerRef.value) return

  const padding = 12
  const minLeft = (tooltipEl.offsetWidth / 2) + padding
  const maxLeft = annotationLayerRef.value.clientWidth - (tooltipEl.offsetWidth / 2) - padding
  const nextLeft = Math.min(Math.max(centerLeft, minLeft), Math.max(minLeft, maxLeft))
  const tooltipHeight = tooltipEl.offsetHeight
  const fitsTop = top - tooltipHeight >= padding

  annotationTooltip.value = {
    ...annotationTooltip.value,
    left: nextLeft,
    top: fitsTop ? top : (anchorRect.bottom - layerRect.top + 8),
    placement: fitsTop ? 'top' : 'bottom',
  }
}

const handleAnnotationPointerMove = (event: MouseEvent) => {
  const target = event.target as HTMLElement | null
  if (!target) return
  if (target.closest('.annotation-tooltip')) {
    clearTooltipHideTimer()
    return
  }

  const highlight = target.closest('.inline-annotation-highlight') as HTMLElement | null
  if (!highlight) {
    scheduleHideTooltip()
    return
  }

  clearTooltipHideTimer()
  const ids = (highlight.dataset.annotationIds || '')
    .split(',')
    .map(item => Number(item))
    .filter(item => Number.isFinite(item))

  const items = getAnnotationByIds(ids)
  if (!items.length) {
    hideAnnotationTooltip()
    return
  }

  void updateAnnotationTooltip(highlight, items)
}

const loadArticle = async () => {
  if (!articleId.value) return
  loading.value = true
  try {
    const result = await userContentApi.article(articleId.value)
    article.value = result
    liked.value = Boolean(result.liked)
    favorited.value = Boolean(result.favorited)
    likeCount.value = Number(result.like_count || 0)
    favoriteCount.value = Number(result.favorite_count || 0)
    shareCount.value = Number(result.share_count || 0)
    if (result.status === 7) {
      void userContentApi.recordView(articleId.value).catch(() => undefined)
    }
  } catch (error) {
    article.value = null
    toast.error('加载投稿详情失败')
  } finally {
    loading.value = false
  }
}

const loadComments = async () => {
  if (!articleId.value || !canUsePlatformInteractions.value) {
    comments.value = []
    return
  }
  commentLoading.value = true
  try {
    const result = await userContentApi.comments(articleId.value, { page_no: 1, page_size: 50 })
    comments.value = result.items
  } catch (error) {
    comments.value = []
    toast.error('加载评论失败')
  } finally {
    commentLoading.value = false
  }
}

const fetchAllAnnotations = async () => {
  if (!articleId.value) return []
  const allAnnotations: ArticleAnnotationInfo[] = []
  const requestPageSize = 50
  let currentPage = 1
  let totalPages = 1

  while (currentPage <= totalPages) {
    const result = await userContentApi.annotations(articleId.value, {
      page_no: currentPage,
      page_size: requestPageSize,
    })
    const pageItems = result.items || []
    allAnnotations.push(...pageItems)
    totalPages = Math.max(1, Math.ceil(Number(result.total || 0) / requestPageSize))
    if (pageItems.length === 0) break
    currentPage += 1
  }

  return allAnnotations
}

const loadAnnotations = async () => {
  if (!articleId.value || !canAnnotate.value) {
    annotations.value = []
    return
  }
  annotationLoading.value = true
  try {
    annotations.value = await fetchAllAnnotations()
  } catch (error) {
    annotations.value = []
    toast.error('加载划线评论失败')
  } finally {
    annotationLoading.value = false
  }
}

const captureAnnotationSelection = () => {
  if (!contentRef.value || !canAnnotate.value) return
  const draft = resolveSelectionDraft(contentRef.value, window.getSelection())
  if (!draft) return
  annotationDraft.value = draft
  hideAnnotationTooltip()
}

const clearAnnotationDraft = () => {
  annotationDraft.value = {
    quoteText: '',
    startOffset: null,
    endOffset: null,
  }
  annotationText.value = ''
  window.getSelection()?.removeAllRanges()
}

const submitAnnotation = async () => {
  if (!article.value || !annotationDraft.value.quoteText) return
  const content = annotationText.value.trim()
  if (!content) {
    toast.warning('请先输入划线评论内容')
    return
  }

  annotationSubmitting.value = true
  try {
    await userContentApi.createAnnotation(article.value.id, {
      quote_text: annotationDraft.value.quoteText,
      content,
      anchor_key: `article-${article.value.id}`,
      start_offset: annotationDraft.value.startOffset ?? undefined,
      end_offset: annotationDraft.value.endOffset ?? undefined,
    })
    toast.success('划线评论已发布')
    clearAnnotationDraft()
    await loadAnnotations()
  } catch (error) {
    toast.error('发布划线评论失败')
  } finally {
    annotationSubmitting.value = false
  }
}

const canDeleteAnnotation = (item: ArticleAnnotationInfo) => {
  const ownerId = item.user_id ?? item.userId ?? null
  return Boolean(currentUserId.value && ownerId === currentUserId.value)
}

const isDeletingAnnotation = (annotationId: number) => deletingAnnotationIds.value.includes(annotationId)

const deleteAnnotation = async (item: ArticleAnnotationInfo) => {
  if (!article.value || !canDeleteAnnotation(item)) return

  try {
    await confirm('确认删除这条划线评论吗？', '删除划线评论')
  } catch (error) {
    return
  }

  deletingAnnotationIds.value = [...deletingAnnotationIds.value, item.id]
  try {
    await userContentApi.deleteAnnotation(article.value.id, item.id)
    annotations.value = annotations.value.filter(entry => entry.id !== item.id)
    annotationTooltip.value.items = annotationTooltip.value.items.filter(entry => entry.id !== item.id)
    if (!annotationTooltip.value.items.length) {
      hideAnnotationTooltip()
    }
    toast.success('划线评论已删除')
  } catch (error) {
    toast.error('删除划线评论失败')
  } finally {
    deletingAnnotationIds.value = deletingAnnotationIds.value.filter(id => id !== item.id)
  }
}

const toggleLike = async () => {
  if (!article.value) return
  try {
    if (liked.value) {
      await userContentApi.unlike(article.value.id)
      liked.value = false
      likeCount.value = Math.max(likeCount.value - 1, 0)
      toast.success('已取消点赞')
      return
    }

    await userContentApi.like(article.value.id)
    liked.value = true
    likeCount.value += 1
    toast.success('已点赞')
  } catch (error) {
    toast.error('点赞操作失败')
  }
}

const toggleFavorite = async () => {
  if (!article.value) return
  try {
    if (favorited.value) {
      await userContentApi.unfavorite(article.value.id)
      favorited.value = false
      favoriteCount.value = Math.max(favoriteCount.value - 1, 0)
      toast.success('已取消收藏')
      return
    }

    await userContentApi.favorite(article.value.id)
    favorited.value = true
    favoriteCount.value += 1
    toast.success('已收藏')
  } catch (error) {
    toast.error('收藏操作失败')
  }
}

const submitComment = async () => {
  if (!article.value) return
  const content = commentText.value.trim()
  if (!content) {
    toast.warning('请先输入评论内容')
    return
  }

  commentSubmitting.value = true
  try {
    await userContentApi.createComment(article.value.id, { content })
    commentText.value = ''
    toast.success('评论已提交，审核通过后显示')
  } catch (error) {
    toast.error('发表评论失败')
  } finally {
    commentSubmitting.value = false
  }
}

const shareArticle = async () => {
  if (!article.value) return
  const url = window.location.href
  const recordShare = async () => {
    await userContentApi.share(article.value!.id)
    shareCount.value += 1
  }

  if (navigator.share) {
    try {
      await navigator.share({ title: article.value.title, text: article.value.summary || '', url })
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

  try {
    await navigator.clipboard.writeText(url)
    await recordShare()
    toast.success('分享链接已复制')
  } catch (error) {
    toast.error('分享失败')
  }
}

const openWechatArticle = () => {
  if (!wechatArticleUrl.value) {
    toast.warning('公众号原文暂未配置')
    return
  }
  window.open(wechatArticleUrl.value, '_blank', 'noopener,noreferrer')
}

const openAuthorProfile = () => {
  if (!articleAuthorId.value) return
  void router.push(`/web/users/${articleAuthorId.value}`)
}

const initialize = async () => {
  clearAnnotationDraft()
  hideAnnotationTooltip()
  await loadArticle()
  await Promise.all([
    loadAnnotations(),
    loadComments(),
  ])
}

watch(articleId, () => {
  if (!articleId.value) return
  void initialize()
}, { immediate: true })
</script>

<style scoped lang="scss">
.article-detail {
  .page-heading {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 24px;

    h2 {
      margin: 0;
      color: #0f172a;
      font-size: 20px;
      font-weight: 700;
    }
  }

  .detail-layout {
    width: 100%;
    margin: 0 auto;
  }

  .article-main {
    background: var(--primary-surface-bg);
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 16px;
    box-shadow: 0 10px 30px rgba(var(--primary-color-rgb), 0.06);
    overflow: hidden;
    min-width: 0;
  }

  .loading-state,
  .empty-state {
    display: flex;
    min-height: 320px;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    text-align: center;
  }

  .article-cover img {
    display: block;
    width: 100%;
    max-height: 500px;
    object-fit: cover;
  }

  .article-header {
    padding: 34px clamp(24px, 4vw, 56px) 18px;
  }

  .header-main {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 28px;
  }

  .article-copy {
    min-width: 0;
    flex: 1;
  }

  .article-tags {
    display: flex;
    gap: 10px;
    margin-bottom: 14px;
  }

  h1 {
    margin: 0;
    color: #0f172a;
    font-size: 32px;
    line-height: 1.35;
    letter-spacing: 0;
  }

  .summary {
    margin: 14px 0 0;
    color: #64748b;
    font-size: 15px;
    line-height: 1.8;
  }

  .meta-row {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
    margin-top: 18px;
    color: #94a3b8;
    font-size: 13px;

    span {
      display: inline-flex;
      align-items: center;
      gap: 5px;
    }
  }

  .author-panel {
    display: inline-flex;
    align-items: center;
    gap: 10px;
    flex: 0 0 auto;
    max-width: 360px;
    margin-top: 42px;
    padding: 0;
    border: 0;
    background: transparent;
    color: inherit;
    cursor: pointer;
    font: inherit;
    line-height: 1;
    text-align: left;

    &:disabled {
      cursor: default;
    }

    &:hover:not(:disabled) strong {
      color: var(--primary-color);
    }
  }

  .author-badge {
    display: inline-flex;
    align-items: center;
    height: 22px;
    padding: 0 8px;
    border-radius: 6px;
    background: rgba(var(--primary-color-rgb), 0.1);
    color: var(--primary-color);
    font-size: 12px;
    font-weight: 700;
    white-space: nowrap;
  }

  .author-avatar {
    width: 30px;
    height: 30px;
    flex: 0 0 30px;
  }

  .author-text {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 5px;
    overflow: hidden;

    strong {
      overflow: hidden;
      color: #1e293b;
      font-size: 14px;
      font-weight: 700;
      line-height: 1.2;
      text-overflow: ellipsis;
      white-space: nowrap;
      transition: color 0.2s;
    }

    small {
      overflow: hidden;
      color: #94a3b8;
      font-size: 12px;
      line-height: 1.2;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .article-video {
    display: block;
    width: calc(100% - clamp(48px, 8vw, 112px));
    margin: 8px auto 0;
    border-radius: 12px;
    background: #0f172a;
  }

  .article-content-stage {
    position: relative;
  }

  .article-content {
    padding: 20px clamp(24px, 4vw, 56px) 48px;
    color: #334155;
    font-size: 16px;
    line-height: 1.9;
    word-break: break-word;
    overflow-x: hidden;

    &.preview {
      position: relative;
      max-height: 520px;
      padding-bottom: 96px;
      overflow: hidden;

      &::after {
        content: '';
        position: absolute;
        right: 0;
        bottom: 0;
        left: 0;
        height: 150px;
        background: linear-gradient(rgba(255, 255, 255, 0), var(--primary-surface-bg) 78%);
        pointer-events: none;
      }
    }

    :deep(*) {
      max-width: 100% !important;
      box-sizing: border-box !important;
      word-wrap: break-word !important;
    }

    :deep(section) {
      max-width: 100%;
      box-sizing: border-box;
    }

    :deep(img) {
      max-width: 100% !important;
      height: auto;
      border-radius: 0;
      vertical-align: middle;
      display: inline-block;
    }

    :deep(figure) {
      max-width: 100%;
      margin: 18px 0;
    }

    :deep(table) {
      max-width: 100%;
      border-collapse: collapse;
    }

    :deep(pre) {
      white-space: pre-wrap;
      overflow-wrap: anywhere;
      max-width: 100%;
    }

    :deep(p) {
      margin: 0;
    }

    :deep(h1),
    :deep(h2),
    :deep(h3),
    :deep(h4),
    :deep(h5),
    :deep(h6) {
      margin: 0.5em 0;
      font-weight: bold;
    }

    :deep(ul),
    :deep(ol) {
      padding-left: 20px;
      margin: 1em 0;
      list-style: auto;
    }

    :deep(.inline-annotation-highlight) {
      display: inline;
      padding: 0 1px;
      border-radius: 4px;
      cursor: pointer;
      box-decoration-break: clone;
      -webkit-box-decoration-break: clone;
      transition: filter 0.2s ease;
    }

    :deep(.inline-annotation-highlight:hover) {
      filter: brightness(0.96);
    }
  }

  .annotation-tooltip {
    position: absolute;
    z-index: 20;
    width: min(360px, calc(100% - 24px));
    transform: translate(-50%, calc(-100% - 8px));
    pointer-events: auto;
  }

  .annotation-tooltip.bottom {
    transform: translate(-50%, 8px);
  }

  .annotation-tooltip-card {
    padding: 14px;
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 14px;
    background: rgba(255, 255, 255, 0.98);
    box-shadow: 0 18px 40px rgba(15, 23, 42, 0.16);

    & + .annotation-tooltip-card {
      margin-top: 10px;
    }
  }

  .annotation-tooltip-quote {
    color: #64748b;
    font-size: 12px;
    line-height: 1.6;
  }

  .annotation-tooltip-content {
    margin: 8px 0 0;
    color: #1e293b;
    font-size: 14px;
    line-height: 1.7;
    white-space: pre-wrap;
  }

  .annotation-tooltip-meta {
    display: flex;
    justify-content: space-between;
    gap: 12px;
    margin-top: 10px;
    color: #94a3b8;
    font-size: 12px;
  }

  .annotation-tooltip-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 6px;
  }

  .annotation-panel {
    margin: -18px clamp(24px, 4vw, 56px) 36px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 14px;
    background: rgba(var(--primary-color-rgb), 0.03);
    overflow: hidden;
  }

  .annotation-panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    padding: 18px 18px 14px;
    border-bottom: 1px solid rgba(var(--primary-color-rgb), 0.12);

    h3 {
      margin: 0;
      color: #0f172a;
      font-size: 16px;
      font-weight: 800;
    }

    p {
      margin: 6px 0 0;
      color: #64748b;
      font-size: 12px;
      line-height: 1.5;
    }

    span {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-width: 26px;
      height: 26px;
      padding: 0 8px;
      border-radius: 999px;
      background: rgba(var(--primary-color-rgb), 0.1);
      color: var(--primary-color);
      font-size: 12px;
      font-weight: 800;
    }
  }

  .annotation-composer {
    padding: 18px;
    background: #fff;
  }

  .annotation-quote {
    margin-bottom: 12px;
    padding: 10px 12px;
    border-left: 3px solid var(--primary-color);
    border-radius: 8px;
    background: rgba(var(--primary-color-rgb), 0.08);
    color: #334155;
    font-size: 13px;
    line-height: 1.6;
  }

  .annotation-composer textarea {
    width: 100%;
    min-height: 86px;
    padding: 12px;
    border: 1px solid #dbe3ee;
    border-radius: 10px;
    background: #fff;
    color: #1e293b;
    font-size: 14px;
    line-height: 1.7;
    resize: vertical;
    outline: none;

    &:focus {
      border-color: var(--primary-color);
      box-shadow: 0 0 0 3px rgba(var(--primary-color-rgb), 0.12);
    }
  }

  .annotation-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-top: 10px;
    color: #94a3b8;
    font-size: 12px;

    > div {
      display: inline-flex;
      gap: 8px;
    }
  }

  .annotation-empty {
    padding: 22px 18px;
    background: #fff;
    color: #94a3b8;
    text-align: center;
    font-size: 13px;
  }

  .wechat-read-gate {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 18px;
    margin: -54px clamp(24px, 4vw, 56px) 40px;
    padding: 20px 22px;
    position: relative;
    z-index: 2;
    border: 1px solid rgba(var(--primary-color-rgb), 0.16);
    border-radius: 14px;
    background: #fff;
    box-shadow: 0 16px 40px rgba(15, 23, 42, 0.08);

    strong {
      display: block;
      color: #0f172a;
      font-size: 16px;
      font-weight: 800;
    }

    p {
      margin: 5px 0 0;
      color: #64748b;
      font-size: 13px;
      line-height: 1.6;
    }
  }

  .wechat-read-btn {
    flex: 0 0 auto;
    border-radius: 999px;
    padding-inline: 18px;
    white-space: nowrap;
  }

  .asset-gallery {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px;
    padding: 0 clamp(24px, 4vw, 56px) 42px;

    img {
      width: 100%;
      border-radius: 12px;
      object-fit: cover;
    }
  }

  @media (max-width: 760px) {
    .header-main {
      flex-direction: column;
      gap: 18px;
    }

    .author-panel {
      max-width: 100%;
      margin-top: 0;
    }

    .annotation-tooltip {
      width: calc(100% - 16px);
    }

    .wechat-read-gate {
      flex-direction: column;
      align-items: flex-start;
    }

    .asset-gallery {
      grid-template-columns: 1fr;
    }
  }
}
</style>
