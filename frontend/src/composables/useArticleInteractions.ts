import { userContentApi, type ArticleInfo } from '@/api/content'
import { toast } from '@/lib/toast'

type ArticleList = ArticleInfo[]

type InteractionListSource = ArticleList | (() => ArticleList)

type InteractionOptions = {
  lists?: InteractionListSource[]
  isInteractive?: (article: ArticleInfo) => boolean
  messages?: {
    liked?: string
    unliked?: string
    favorited?: string
    unfavorited?: string
    unavailable?: string
    likeFailed?: string
    favoriteFailed?: string
  }
  onFavorited?: (article: ArticleInfo, nextCount: number) => void
  onUnfavorited?: (article: ArticleInfo) => void
}

const defaultMessages = {
  liked: '已点赞',
  unliked: '已取消点赞',
  favorited: '已收藏',
  unfavorited: '已取消收藏',
  unavailable: '未发布稿件暂不支持点赞或收藏',
  likeFailed: '点赞操作失败',
  favoriteFailed: '收藏操作失败',
}

const publishedStatuses = new Set([8, 9])

const defaultIsInteractive = (article: ArticleInfo) => publishedStatuses.has(Number(article.status))

export function useArticleInteractions(options: InteractionOptions = {}) {
  const messages = { ...defaultMessages, ...options.messages }
  const isInteractive = options.isInteractive ?? defaultIsInteractive

  const resolveLists = () => (options.lists || [])
    .map(source => typeof source === 'function' ? source() : source)
    .filter(Boolean)

  const updateArticleAcrossLists = (id: number, updater: (item: ArticleInfo) => void) => {
    resolveLists().forEach(list => {
      list.forEach(item => {
        if (item.id === id) updater(item)
      })
    })
  }

  const ensureInteractive = (article: ArticleInfo) => {
    if (isInteractive(article)) return true
    toast.info(messages.unavailable)
    return false
  }

  const toggleLike = async (article: ArticleInfo) => {
    if (!ensureInteractive(article)) return

    const wasLiked = Boolean(article.liked)
    const previousCount = Number(article.like_count || 0)
    const nextCount = wasLiked ? Math.max(previousCount - 1, 0) : previousCount + 1

    updateArticleAcrossLists(article.id, item => {
      item.liked = !wasLiked
      item.like_count = nextCount
    })

    try {
      if (wasLiked) {
        await userContentApi.unlike(article.id)
        toast.success(messages.unliked)
        return
      }
      await userContentApi.like(article.id)
      toast.success(messages.liked)
    } catch (error) {
      updateArticleAcrossLists(article.id, item => {
        item.liked = wasLiked
        item.like_count = previousCount
      })
      toast.error(error instanceof Error ? error.message : messages.likeFailed)
    }
  }

  const toggleFavorite = async (article: ArticleInfo) => {
    if (!ensureInteractive(article)) return

    const wasFavorited = Boolean(article.favorited)
    const previousCount = Number(article.favorite_count || 0)
    const nextCount = wasFavorited ? Math.max(previousCount - 1, 0) : previousCount + 1

    updateArticleAcrossLists(article.id, item => {
      item.favorited = !wasFavorited
      item.favorite_count = nextCount
    })

    try {
      if (wasFavorited) {
        await userContentApi.unfavorite(article.id)
        options.onUnfavorited?.(article)
        toast.success(messages.unfavorited)
        return
      }
      await userContentApi.favorite(article.id)
      options.onFavorited?.(article, nextCount)
      toast.success(messages.favorited)
    } catch (error) {
      updateArticleAcrossLists(article.id, item => {
        item.favorited = wasFavorited
        item.favorite_count = previousCount
      })
      toast.error(error instanceof Error ? error.message : messages.favoriteFailed)
    }
  }

  return {
    toggleLike,
    toggleFavorite,
    updateArticleAcrossLists,
  }
}
