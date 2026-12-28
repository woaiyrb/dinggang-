<template>
  <div class="audit-detail-page">
    <div class="page-header">
      <Button variant="ghost" size="icon-sm" @click="goBack">
        <ArrowLeft class="w-5 h-5" />
      </Button>
      <h1>稿件审核详情</h1>
    </div>

    <template v-if="loading">
      <div class="loading-panel">
        <Loader2 class="w-8 h-8 animate-spin text-primary" />
      </div>
    </template>

    <template v-else>
      <div class="detail-grid">
        <article
          v-if="article"
          class="article-panel"
        >
          <header class="article-panel-header">
            <div class="header-tags">
              <span
                class="tag-chip"
                :class="article.type === 2 ? 'tag-chip-video' : 'tag-chip-graphic'"
              >
                {{ article.category_name || (article.type === 2 ? '视频稿件' : '图文稿件') }}
              </span>
              <span class="tag-chip" :class="statusChipClass">
                {{ article.status_text || '未知状态' }}
              </span>
            </div>

            <h1>{{ article.title }}</h1>

            <div class="header-meta">
              <span>分队：{{ article.team_name || '-' }}</span>
              <span>作者：{{ article.author_name || '-' }}</span>
              <span>时间：{{ formatDate(article.submitted_time || article.gmt_create) }}</span>
            </div>

            <div v-if="article.summary" class="summary-box">
              <strong>摘要：</strong>{{ article.summary }}
            </div>
          </header>

          <div v-if="article.type === 2 && article.video_url" class="video-box">
            <video :src="article.video_url" controls class="max-w-full max-h-[480px]" />
          </div>

          <div
            ref="annotationLayerRef"
            class="article-content-stage"
            @mousemove="handleAnnotationPointerMove"
            @mouseleave="hideAnnotationTooltip"
          >
            <section
              ref="contentRef"
              class="rich-content"
              @mouseup="captureAnnotationSelection"
              v-html="annotatedContent"
            />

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
                  <span>{{ formatTime(item.gmt_create || item.gmtCreate) }}</span>
                </div>
                <div class="annotation-tooltip-actions">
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
                <p>评论显示在正文划线内容上方，列表区已移除。</p>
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
                class="annotation-textarea"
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
            <div v-else class="annotation-empty">选中正文中的文字后可以添加划线评论。</div>
          </section>

          <section v-if="hasAssets" class="assets-section">
            <h3>附件与图片</h3>
            <div class="assets-grid">
              <img
                v-for="asset in imageAssets"
                :key="asset.id"
                :src="asset.url"
                class="asset-thumb"
                @click="previewImage = asset.url"
              />
            </div>
          </section>
        </article>

        <aside v-if="article" class="side-panel">
          <section
            v-if="canAudit && !hasAudited"
            class="panel-card"
          >
            <h3 class="panel-title">审核控制台</h3>

            <div class="action-buttons">
              <Button variant="default" class="approve-btn" :disabled="auditing" @click="handleAudit(1)">
                <Loader2 v-if="auditing" class="w-4 h-4 animate-spin mr-1" />
                审核通过
              </Button>
              <Button variant="outline" class="edit-pass-btn" :disabled="auditing" @click="openEditDialog">
                修改稿件后通过
              </Button>
            </div>

            <div class="return-workflow">
              <div class="return-workflow-head">
                <strong>退回处理</strong>
                <span>目标层级不得高于当前第 {{ article.status }} 级</span>
              </div>
              <Button variant="outline" class="return-student-btn" :disabled="auditing" @click="handleReturnToStudent">
                退回学生修改
              </Button>
              <p class="return-tip">学生重新提交后，将从第一审重新经过完整三审三校。</p>
              <div class="return-level-row">
                <select v-model.number="returnLevel" class="common-input" aria-label="选择退回审核层级">
                  <option :value="null" disabled>选择审核层级</option>
                  <option v-for="option in returnLevelOptions" :key="option.value" :value="option.value">
                    {{ option.label }}
                  </option>
                </select>
                <Button
                  variant="outline"
                  class="return-level-btn"
                  :disabled="auditing || returnLevel === null"
                  @click="handleReturnToLevel"
                >
                  退回该层
                </Button>
              </div>
            </div>

            <Button variant="destructive" class="reject-btn" :disabled="auditing" @click="handleAudit(3)">
              直接驳回
            </Button>

            <div class="field-block">
              <label class="field-label">审核意见（选填）</label>
              <textarea
                v-model="comment"
                :rows="3"
                maxlength="200"
                placeholder="请输入修改意见或驳回原因..."
                class="common-textarea"
              />
              <div v-if="comment.length > 0" class="field-count">{{ comment.length }}/200</div>
            </div>

            <div class="check-row">
              <Checkbox :checked="notifyAuthor" @update:checked="notifyAuthor = Boolean($event)" id="notify-author" />
              <Label for="notify-author">通知投稿人和已审核人员</Label>
            </div>
          </section>

          <section v-if="showPublishPanel" class="panel-card">
            <div class="panel-head">
              <h3 class="panel-title">发布配置</h3>
              <p>审核通过后可发布到微信公众号、官网，也可以同时发布。</p>
            </div>

            <div v-if="!canPublish" class="warning-box">
              {{ publishBlockedMessage }}
            </div>

            <template v-else>
              <div class="field-block">
                <label class="field-label">发布渠道</label>
                <div class="channel-list">
                  <div v-for="ch in channelOptions" :key="ch.value" class="check-row">
                    <Checkbox
                      :checked="publishForm.channels.includes(ch.value)"
                      @update:checked="toggleChannel(ch.value, Boolean($event))"
                      :id="'ch-' + ch.value"
                    />
                    <Label :for="'ch-' + ch.value">{{ ch.label }}</Label>
                  </div>
                </div>
              </div>

              <div v-if="publishForm.channels.includes('wechat')" class="field-block">
                <label class="field-label">公众号原文链接（选填）</label>
                <input
                  v-model.trim="publishForm.external_url"
                  type="url"
                  maxlength="1000"
                  placeholder="粘贴微信公众号文章链接，学生端继续阅读全文会跳转到这里"
                  class="common-input"
                />
                <p class="field-tip">不填写时，学生端会提示公众号原文暂未配置。</p>
              </div>

              <div v-if="publishForm.channels.includes('official_site')" class="field-block">
                <label class="field-label">官网文章分类</label>
                <select
                  v-model="publishForm.official_site_category_code"
                  class="common-input"
                >
                  <option value="" disabled>请选择官网分类</option>
                  <option v-for="cat in officialSiteCategories" :key="cat.code" :value="cat.code">
                    {{ cat.name }}
                  </option>
                </select>
                <p class="field-tip">选择「官网」后必选，稿件将推送到官网对应分类。</p>
              </div>

              <div v-if="publishForm.channels.includes('wechat')" class="wechat-setting-box">
                <label class="field-label">微信公众号发布设置</label>

                <div class="field-block radio-block">
                  <span class="field-sub-label">公众号推送模式</span>
                  <div class="radio-row">
                    <label class="radio-item">
                      <input type="radio" v-model="publishForm.publish_mode" :value="0" />
                      <span>仅平台展示</span>
                    </label>
                    <label class="radio-item">
                      <input type="radio" v-model="publishForm.publish_mode" :value="1" />
                      <span>发布 (Free Publish)</span>
                    </label>
                    <label class="radio-item">
                      <input type="radio" v-model="publishForm.publish_mode" :value="2" />
                      <span>群发 (Mass Send)</span>
                    </label>
                  </div>
                  <p class="field-tip">
                    “发布”不会向用户推送消息，也不会占用群发次数；“群发”会向所有关注用户推送。只想在平台显示时请选择“仅平台展示”。
                  </p>
                </div>

                <div class="check-row top-divider">
                  <Checkbox
                    :checked="publishForm.wechat_need_open_comment"
                    id="wechat-open-comment"
                    @update:checked="publishForm.wechat_need_open_comment = Boolean($event)"
                  />
                  <Label for="wechat-open-comment">开启公众号留言</Label>
                </div>
                <div class="check-row">
                  <Checkbox
                    :checked="publishForm.wechat_only_fans_can_comment"
                    id="wechat-fans-comment"
                    @update:checked="publishForm.wechat_only_fans_can_comment = Boolean($event)"
                  />
                  <Label for="wechat-fans-comment">仅粉丝可留言</Label>
                </div>
              </div>

              <div class="field-block">
                <label class="field-label">发布备注（选填）</label>
                <textarea
                  v-model="publishForm.publish_remark"
                  :rows="2"
                  maxlength="200"
                  placeholder="请输入发布备注..."
                  class="common-textarea"
                />
                <div v-if="publishForm.publish_remark.length > 0" class="field-count">{{ publishForm.publish_remark.length }}/200</div>
              </div>

              <Button variant="default" class="publish-btn" @click="handlePublish">
                发布到选中渠道
              </Button>
            </template>
          </section>

          <section class="panel-card">
            <h3 class="panel-title">审核流程</h3>
            <div class="records-list">
              <div
                v-for="record in displayRecords"
                :key="record.id"
                class="record-item"
              >
                <div class="record-head">
                  <span class="record-name">{{ (record.stage_code === 0 || record.audit_step === 0) ? 'AI审核' : (record.auditor_name || '系统') }}</span>
                  <span class="record-chip" :class="getRecordTone(record)">
                    {{ record.action_text || record.to_status_text || '流转' }}
                  </span>
                  <span class="record-stage">
                    {{ record.stage_name || stageText(record.stage_code || record.audit_step) }}
                  </span>
                  <span class="record-time">{{ record.gmt_create ? formatTime(record.gmt_create) : '-' }}</span>
                </div>
                <p v-if="record.action !== 99" class="record-comment">{{ record.comment || '无审核意见' }}</p>
              </div>

              <div v-if="!displayRecords.length" class="empty-records">暂无审核记录</div>
            </div>
          </section>
        </aside>

        <div v-if="!article && !loading" class="empty-panel">
          <p class="text-muted-foreground">稿件不存在或无权查看</p>
        </div>
      </div>
    </template>

    <Dialog :open="!!previewImage" @update:open="(v: boolean) => !v && (previewImage = '')">
      <DialogContent class="max-w-3xl">
        <DialogHeader>
          <DialogTitle>图片预览</DialogTitle>
        </DialogHeader>
        <img :src="previewImage" class="w-full rounded-lg" />
      </DialogContent>
    </Dialog>

    <Dialog :open="publishing" @update:open="() => {}">
      <DialogContent class="max-w-sm" @pointer-down-outside.prevent @escape-key-down.prevent>
        <div class="publishing-dialog">
          <Loader2 class="w-10 h-10 animate-spin text-primary" />
          <p>正在发布稿件，请稍候...</p>
        </div>
      </DialogContent>
    </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Loader2 } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Label } from '@/components/ui/label'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  adminArticleAnnotationApi,
  adminContentApi,
  type ArticleAnnotationInfo,
  type ArticleInfo,
  type AuditRecordInfo,
} from '@/api/content'
import { getAuditPermissions, type AuditPermission } from '@/api/auditPermission'
import { useUserStore } from '@/store/user'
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
const article = ref<ArticleInfo | null>(null)
const records = ref<AuditRecordInfo[]>([])
const annotations = ref<ArticleAnnotationInfo[]>([])
const auditPermissions = ref<AuditPermission[]>([])
const comment = ref('')
const annotationText = ref('')
const annotationLoading = ref(false)
const annotationSubmitting = ref(false)
const notifyAuthor = ref(true)
const hasAudited = ref(false)
const auditing = ref(false)
const returnLevel = ref<number | null>(null)
const publishing = ref(false)
const previewImage = ref('')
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
const publishForm = ref({
  channels: ['official_site'],
  official_site_category_code: '',
  external_url: '',
  publish_remark: '',
  publish_mode: 0,
  wechat_need_open_comment: false,
  wechat_only_fans_can_comment: false,
})

const channelOptions = [
  { value: 'wechat', label: '微信公众号' },
  { value: 'official_site', label: '官网' },
]

const officialSiteCategories = [
  { code: 'internship_intro', name: '顶岗简介' },
  { code: 'leader_care', name: '领导关怀' },
  { code: 'work_record', name: '工作纪实' },
  { code: 'practice_features', name: '实践特色' },
  { code: 'logo_theme_song', name: '标识主题曲' },
  { code: 'latest_news', name: '最新动态' },
  { code: 'notice', name: '通知通告' },
  { code: 'base_echo', name: '基地回声' },
  { code: 'ethics_practice', name: '师德践行' },
  { code: 'ethics_story', name: '师德故事' },
  { code: 'aesthetic_education', name: '美育浸润' },
  { code: 'labor_education', name: '劳动教育' },
  { code: 'teaching_practice', name: '教学实践' },
  { code: 'research_world', name: '教研天地' },
  { code: 'teaching_competition', name: '教学竞技' },
  { code: 'comprehensive_education', name: '综合育人' },
  { code: 'self_development', name: '自主发展' },
  { code: 'reflection_improvement', name: '反思提升' },
  { code: 'research_survey', name: '调查研究' },
  { code: 'role_model', name: '榜样力量' },
  { code: 'party_youth_league', name: '党团建设' },
  { code: 'theoretical_learning', name: '理论学习' },
  { code: 'rules_regulations', name: '规章制度' },
  { code: 'party_youth_activity', name: '党团活动' },
  { code: 'tutor_team', name: '导师队伍' },
  { code: 'organizational_structure', name: '组织架构' },
  { code: 'tutor_rules', name: '导师规章' },
  { code: 'famous_teacher', name: '名师风采' },
  { code: 'management_platform', name: '管理平台' },
  { code: 'mooc_learning', name: '慕课学习' },
  { code: 'download_area', name: '下载专区' },
  { code: 'practice_education', name: '实践育人' },
  { code: 'CAT-HIST-ARCHIVE', name: '历史归档文章' },
]

const articleId = computed(() => Number(route.params.id))

const auditStageLabels: Record<number, string> = {
  1: '分队宣传员审核',
  2: '驻县教师审核',
  3: '中心宣传员审核',
  4: '新闻宣传负责人审核',
  5: '中心负责人审核',
}

const returnLevelOptions = computed(() => {
  const currentLevel = Number(article.value?.status || 0)
  return Array.from({ length: currentLevel }, (_, index) => {
    const value = index + 1
    return { value, label: `第 ${value} 级 · ${auditStageLabels[value]}` }
  })
})

const canAudit = computed(() => {
  if (!article.value) return false
  const status = Number(article.value.status ?? 0)

  if (['ADMIN', 'SYSTEM_ADMIN'].includes(userStore.roleCode) && status >= 1 && status <= 5) {
    return true
  }

  return auditPermissions.value.some((p) => {
    if (p.audit_level !== status) return false
    if (p.target_team_id == null) return true
    return p.target_team_id === article.value!.team_id
  })
})

const canPublish = computed(() => {
  if (!article.value) return false
  return userStore.isAdmin && article.value.status === 6
})

const showPublishPanel = computed(() => Boolean(article.value && userStore.isAdmin && (article.value.status === 6 || article.value.status === 7)))

const publishBlockedMessage = computed(() => {
  if (!article.value) return ''
  if (!userStore.isAdmin) return '只有管理员可以发布到微信公众号或官网。'
  if (article.value.status === 7) return '稿件已发布，无需重复发布。'
  if (article.value.status !== 6) return '当前稿件还未完成审核通过，只有变为“审核通过”后才能发布。'
  return ''
})

const canAnnotate = computed(() => Boolean(article.value && (article.value.status === 6 || article.value.status === 7)))
const articleContent = computed(() => fixXiumiImagesHtml(article.value?.content || '<p class="text-center text-slate-400 py-10">暂无正文内容</p>'))
const annotatedContent = computed(() => buildAnnotatedHtml(articleContent.value, annotations.value))

const statusChipClass = computed(() => {
  const status = article.value?.status || 0
  if (status === 6) return 'status-pass'
  if (status === 7) return 'status-published'
  if (status === 0 || status === 8 || status === 9) return 'status-reject'
  if (status >= 1 && status <= 5) return 'status-reviewing'
  return 'status-other'
})

const stageText = (stage?: number | null) => {
  const map: Record<number, string> = {
    0: '内容检测',
    1: '分队宣传员审核',
    2: '驻县教师审核',
    3: '中心宣传员审核',
    4: '新闻宣传负责人审核',
    5: '中心负责人审核',
  }
  return stage == null ? '审核阶段' : map[Number(stage)] || '历史审核阶段'
}

const imageAssets = computed(() => {
  if (!article.value) return []
  return (article.value.assets || []).filter(asset => asset.asset_type === 1 && asset.url)
})

const hasAssets = computed(() => imageAssets.value.length > 0)

const formatDate = (value?: string | null) => {
  if (!value) return '-'
  return value.slice(0, 16).replace('T', ' ')
}

const formatTime = (value?: string | null) => {
  if (!value) return '-'
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? value.slice(5, 16)
    : date.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

const getRecordTone = (record: { action?: number }) => {
  const act = record.action || 0
  if (act === 1) return 'record-success'
  if (act === 2) return 'record-return'
  if (act === 3) return 'record-reject'
  if (act === 4) return 'record-info'
  if (act === 99) return 'record-pending'
  return 'record-default'
}

type DisplayAuditRecord = Omit<AuditRecordInfo, 'id' | 'gmt_create'> & {
  id: number | string
  gmt_create?: string | null
}

const displayRecords = computed<DisplayAuditRecord[]>(() => {
  if (!article.value) return records.value
  const status = article.value.status || 0
  const result: DisplayAuditRecord[] = [...records.value]

  if (status >= 1 && status <= 5) {
    for (let s = 5; s >= status; s -= 1) {
      result.unshift({
        id: `pending-${s}`,
        article_id: article.value.id,
        stage_code: s,
        audit_step: s,
        auditor_name: s === status ? '待审核' : '等待流转',
        action: 99,
        action_text: '待处理',
        stage_name: stageText(s),
        gmt_create: null,
        comment: '',
      })
    }
  } else if (status === 10) {
    for (let s = 5; s >= 1; s -= 1) {
      result.unshift({
        id: `pending-${s}`,
        article_id: article.value.id,
        stage_code: s,
        audit_step: s,
        auditor_name: '等待流转',
        action: 99,
        action_text: '待处理',
        stage_name: stageText(s),
        gmt_create: null,
        comment: '',
      })
    }

    result.unshift({
      id: 'pending-0',
      article_id: article.value.id,
      stage_code: 0,
      audit_step: 0,
      auditor_name: 'AI审核',
      action: 99,
      action_text: '检测中',
      stage_name: stageText(0),
      gmt_create: null,
      comment: '',
    })
  }

  return result
})

const toggleChannel = (value: string, checked: boolean) => {
  if (checked) {
    if (!publishForm.value.channels.includes(value)) {
      publishForm.value.channels = [...publishForm.value.channels, value]
    }
    return
  }

  publishForm.value.channels = publishForm.value.channels.filter(c => c !== value)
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

const fetchAllAnnotations = async () => {
  if (!articleId.value) return []
  const allAnnotations: ArticleAnnotationInfo[] = []
  const requestPageSize = 50
  let currentPage = 1
  let totalPages = 1

  while (currentPage <= totalPages) {
    const result = await adminArticleAnnotationApi.annotations(articleId.value, {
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
  } catch (err) {
    annotations.value = []
    toast.error('加载划线评论失败')
  } finally {
    annotationLoading.value = false
  }
}

const loadData = async () => {
  if (!articleId.value) return
  loading.value = true
  try {
    const [detail, history, permissionsRes] = await Promise.all([
      adminContentApi.article(articleId.value),
      adminContentApi.auditRecords({ page_no: 1, page_size: 50, article_id: articleId.value }),
      getAuditPermissions(userStore.identity?.id),
    ])

    article.value = detail
    records.value = history.items
    auditPermissions.value = permissionsRes.data.data || []

    // 默认用稿件的分类编码填充官网分类
    if (detail.category_code) {
      publishForm.value.official_site_category_code = detail.category_code
    }

    if (detail.status === 6 || detail.status === 7) {
      await loadAnnotations()
    } else {
      annotations.value = []
    }
  } catch (err) {
    toast.error('加载稿件数据失败')
  } finally {
    loading.value = false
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
    await adminArticleAnnotationApi.createAnnotation(article.value.id, {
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

const isDeletingAnnotation = (annotationId: number) => deletingAnnotationIds.value.includes(annotationId)

const deleteAnnotation = async (item: ArticleAnnotationInfo) => {
  if (!article.value) return

  try {
    await confirm('确认删除这条划线评论吗？', '删除划线评论')
  } catch (error) {
    return
  }

  deletingAnnotationIds.value = [...deletingAnnotationIds.value, item.id]
  try {
    await adminArticleAnnotationApi.deleteAnnotation(article.value.id, item.id)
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

type AuditExtras = {
  return_level?: number
  edited_article?: {
    title: string
    summary?: string
    content: string
  }
}

const handleAudit = async (action: number, extras: AuditExtras = {}, successMessage = '审核处理完成') => {
  if (!article.value) return
  auditing.value = true
  try {
    await adminContentApi.processAudit({
      article_id: article.value.id,
      action,
      comment: comment.value,
      notify_related_auditors: notifyAuthor.value,
      ...extras,
    })
    toast.success(successMessage)
    comment.value = ''
    hasAudited.value = true
    returnLevel.value = null
    window.dispatchEvent(new Event('audit-todos-change'))
    await loadData()
  } catch (err) {
    toast.error('处理审核操作失败')
  } finally {
    auditing.value = false
  }
}

const handleReturnToStudent = async () => {
  if (!article.value) return
  try {
    await confirm(
      `确认将《${article.value.title}》退回学生修改吗？学生重新提交后将从第一审开始。`,
      '退回学生修改',
      { confirmButtonText: '确认退回', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  if (!comment.value.trim()) comment.value = '请修改后重新提交'
  await handleAudit(2, { return_level: 0 }, '已退回学生修改')
}

const handleReturnToLevel = async () => {
  if (!article.value || returnLevel.value === null) return
  const targetLevel = returnLevel.value
  try {
    await confirm(
      `确认将《${article.value.title}》退回第 ${targetLevel} 级重新审核吗？`,
      '退回指定审核层级',
      { confirmButtonText: '确认退回', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  if (!comment.value.trim()) comment.value = `退回第 ${targetLevel} 级重新审核`
  await handleAudit(2, { return_level: targetLevel }, `已退回第 ${targetLevel} 级审核`)
}

const openEditDialog = () => {
  if (!article.value) return
  void router.push({
    name: 'UserSubmit',
    query: { audit_article_id: String(article.value.id) },
  })
}

const handlePublish = async () => {
  if (!article.value) return
  if (!publishForm.value.channels.length) {
    toast.warning('请至少选择一个发布渠道')
    return
  }
  if (publishForm.value.channels.includes('official_site') && !publishForm.value.official_site_category_code.trim()) {
    toast.warning('发布到官网时必须选择分类')
    return
  }

  try {
    await confirm('确认发布该稿件吗？', '发布稿件')
    publishing.value = true
    await adminContentApi.publishArticle(article.value.id, {
      channels: publishForm.value.channels,
      official_site_category_code: publishForm.value.channels.includes('official_site') ? publishForm.value.official_site_category_code.trim() || undefined : undefined,
      external_url: publishForm.value.external_url.trim() || undefined,
      publish_remark: publishForm.value.publish_remark.trim() || undefined,
      publish_mode: publishForm.value.channels.includes('wechat') ? publishForm.value.publish_mode : 0,
      wechat_need_open_comment: publishForm.value.channels.includes('wechat') ? publishForm.value.wechat_need_open_comment : undefined,
      wechat_only_fans_can_comment: publishForm.value.channels.includes('wechat') ? publishForm.value.wechat_only_fans_can_comment : undefined,
    })
    toast.success('稿件已发布')
    await loadData()
  } catch (err) {
    if (err !== 'cancel') {
      const message = err instanceof Error ? err.message : '发布失败'
      toast.error(message)
    }
  } finally {
    publishing.value = false
  }
}

const goBack = () => {
  router.push({ name: 'AdminAudit' })
}

watch(articleId, () => {
  if (!articleId.value) return
  clearAnnotationDraft()
  hideAnnotationTooltip()
  void loadData()
}, { immediate: true })
</script>

<style scoped>
.audit-detail-page {
  max-width: 1440px;
  margin: 0 auto;
  padding: 12px 20px 24px;
}

.page-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
  padding: 16px;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.page-header h1 {
  margin: 0;
  color: #1e293b;
  font-size: 20px;
  font-weight: 700;
}

.loading-panel,
.empty-panel {
  display: flex;
  min-height: 320px;
  align-items: center;
  justify-content: center;
  border: 1px solid #e2e8f0;
  border-radius: 20px;
  background: #fff;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 380px;
  gap: 24px;
  align-items: start;
}

.article-panel,
.panel-card {
  border: 1px solid #e2e8f0;
  border-radius: 20px;
  background: #fff;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
}

.article-panel {
  padding: 36px;
  min-width: 0;
  overflow: hidden;
}

.article-panel-header {
  padding-bottom: 24px;
  margin-bottom: 28px;
  border-bottom: 1px solid #e2e8f0;
}

.header-tags {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

.tag-chip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 24px;
  padding: 0 10px;
  border-radius: 8px;
  border: 1px solid transparent;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.tag-chip-video {
  border-color: #bfdbfe;
  background: #eff6ff;
  color: #2563eb;
}

.tag-chip-graphic {
  border-color: #bbf7d0;
  background: #f0fdf4;
  color: #16a34a;
}

.status-pass {
  border-color: #a5f3fc;
  background: #ecfeff;
  color: #0891b2;
}

.status-published {
  border-color: #bbf7d0;
  background: #f0fdf4;
  color: #16a34a;
}

.status-reject {
  border-color: #fecaca;
  background: #fef2f2;
  color: #ef4444;
}

.status-reviewing {
  border-color: #ddd6fe;
  background: #f5f3ff;
  color: #7c3aed;
}

.status-other {
  border-color: #fde68a;
  background: #fffbeb;
  color: #d97706;
}

.article-panel-header h1 {
  margin: 0 0 16px;
  color: #0f172a;
  font-size: 28px;
  font-weight: 800;
  line-height: 1.4;
}

.header-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  color: #64748b;
  font-size: 14px;
  margin-bottom: 16px;
}

.summary-box {
  padding: 12px 16px;
  border-left: 4px solid #16a34a;
  border-radius: 10px;
  background: #f8fafc;
  color: #475569;
  font-size: 14px;
  line-height: 1.7;
}

.video-box {
  display: flex;
  justify-content: center;
  margin-bottom: 28px;
  border-radius: 16px;
  overflow: hidden;
  background: #000;
}

.article-content-stage {
  position: relative;
}

.rich-content {
  margin-bottom: 32px;
  color: #334155;
  font-size: 16px;
  line-height: 1.95;
  word-break: break-word;
}

.rich-content :deep(p) {
  margin: 0 0 20px;
  text-align: justify;
}

.rich-content :deep(img) {
  display: block;
  max-width: 100%;
  max-height: 70vh;
  height: auto;
  margin: 24px auto;
  border-radius: 10px;
  object-fit: contain;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.06);
}

.rich-content :deep(ul),
.rich-content :deep(ol) {
  padding-left: 24px;
  margin-bottom: 20px;
}

.rich-content :deep(.inline-annotation-highlight) {
  display: inline;
  padding: 0 1px;
  border-radius: 4px;
  cursor: pointer;
  box-decoration-break: clone;
  -webkit-box-decoration-break: clone;
  transition: filter 0.2s ease;
}

.rich-content :deep(.inline-annotation-highlight:hover) {
  filter: brightness(0.96);
}

.annotation-tooltip {
  position: absolute;
  z-index: 20;
  width: min(360px, calc(100% - 24px));
  transform: translate(-50%, calc(-100% - 8px));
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
}

.annotation-tooltip-card + .annotation-tooltip-card {
  margin-top: 10px;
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
  margin-top: -8px;
  margin-bottom: 28px;
  border: 1px solid rgba(22, 163, 74, 0.14);
  border-radius: 16px;
  background: #f8fafc;
  overflow: hidden;
}

.annotation-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px;
  border-bottom: 1px solid rgba(22, 163, 74, 0.12);
}

.annotation-panel-head h3 {
  margin: 0;
  color: #0f172a;
  font-size: 16px;
  font-weight: 800;
}

.annotation-panel-head p {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 12px;
  line-height: 1.5;
}

.annotation-panel-head span {
  display: inline-flex;
  min-width: 26px;
  height: 26px;
  align-items: center;
  justify-content: center;
  padding: 0 8px;
  border-radius: 999px;
  background: rgba(22, 163, 74, 0.1);
  color: #16a34a;
  font-size: 12px;
  font-weight: 800;
}

.annotation-composer {
  padding: 18px;
  background: #fff;
}

.annotation-quote {
  margin-bottom: 10px;
  padding: 10px 12px;
  border-left: 3px solid #16a34a;
  border-radius: 8px;
  background: #ecfdf5;
  color: #334155;
  font-size: 13px;
  line-height: 1.6;
}

.annotation-textarea,
.common-textarea {
  width: 100%;
  min-height: 84px;
  padding: 10px 12px;
  border: 1px solid #dbe3ee;
  border-radius: 10px;
  outline: none;
  resize: vertical;
}

.annotation-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
  color: #94a3b8;
  font-size: 12px;
}

.annotation-actions > div {
  display: inline-flex;
  gap: 8px;
}

.annotation-empty {
  padding: 22px 18px;
  background: #fff;
  color: #94a3b8;
  text-align: center;
  font-size: 13px;
}

.assets-section {
  padding-top: 24px;
  border-top: 1px solid #e2e8f0;
}

.assets-section h3 {
  margin: 0 0 16px;
  color: #0f172a;
  font-size: 16px;
}

.assets-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 12px;
}

.asset-thumb {
  width: 100%;
  height: 90px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  object-fit: cover;
  cursor: zoom-in;
}

.side-panel {
  display: flex;
  flex-direction: column;
  gap: 24px;
  position: sticky;
  top: 24px;
  max-height: calc(100vh - 48px);
  overflow-y: auto;
  padding-bottom: 24px;
  scrollbar-width: none;
}

.side-panel::-webkit-scrollbar {
  display: none;
}

.panel-card {
  padding: 24px;
}

.panel-title {
  margin: 0;
  color: #0f172a;
  font-size: 16px;
  font-weight: 700;
}

.panel-head {
  padding-bottom: 12px;
  margin-bottom: 20px;
  border-bottom: 1px solid #e2e8f0;
}

.panel-head p {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 12px;
  line-height: 1.6;
}

.action-buttons {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin: 20px 0;
}

.approve-btn {
  background: #16a34a;
  color: #fff;
}

.approve-btn:hover {
  background: #15803d;
}

.edit-pass-btn {
  border-color: #86efac;
  background: #f0fdf4;
  color: #15803d;
  font-weight: 700;
}

.edit-pass-btn:hover {
  background: #dcfce7;
}

.reject-btn {
  width: 100%;
  margin: 12px 0 20px;
  font-weight: 700;
}

.return-workflow {
  padding: 16px;
  border: 1px solid #fed7aa;
  border-radius: 14px;
  background: #fffaf2;
}

.return-workflow-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}

.return-workflow-head strong {
  color: #9a3412;
  font-size: 13px;
}

.return-workflow-head span,
.return-tip {
  color: #9a6b4a;
  font-size: 11px;
  line-height: 1.5;
}

.return-student-btn,
.return-level-btn {
  border-color: #fdba74;
  background: #fff;
  color: #c2410c;
  font-weight: 700;
}

.return-tip {
  margin: 7px 0 12px;
}

.return-level-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 8px;
}

.edit-audit-form {
  padding-top: 8px;
}

.edit-audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 4px;
}

.audit-editor {
  width: 100%;
  min-height: 520px;
}

.audit-editor :deep(.edui-editor) {
  width: 100% !important;
  z-index: 0 !important;
}

.audit-editor :deep(.edui-editor-iframeholder) {
  width: 100% !important;
}

.field-block {
  margin-bottom: 16px;
}

.field-label,
.field-sub-label {
  display: block;
  margin-bottom: 8px;
  color: #475569;
  font-size: 12px;
  font-weight: 700;
}

.field-sub-label {
  margin-bottom: 10px;
}

.field-count {
  margin-top: 4px;
  color: #94a3b8;
  font-size: 12px;
  text-align: right;
}

.field-tip {
  margin: 6px 0 0;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.6;
}

.check-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.channel-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.common-input {
  display: flex;
  width: 100%;
  height: 40px;
  padding: 8px 12px;
  border: 1px solid #dbe3ee;
  border-radius: 10px;
  background: #fff;
  font-size: 14px;
  outline: none;
}

.common-input:focus,
.common-textarea:focus,
.annotation-textarea:focus {
  border-color: var(--primary-color);
  box-shadow: 0 0 0 3px rgba(var(--primary-color-rgb), 0.12);
}

.wechat-setting-box {
  margin-bottom: 16px;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
}

.radio-block {
  margin-bottom: 0;
}

.radio-row {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.radio-item {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #334155;
  font-size: 14px;
  cursor: pointer;
}

.top-divider {
  padding-top: 12px;
  margin-top: 12px;
  border-top: 1px solid #e2e8f0;
}

.publish-btn {
  width: 100%;
  font-weight: 700;
}

.warning-box {
  padding: 12px 14px;
  border: 1px solid #fde68a;
  border-radius: 10px;
  background: #fffbeb;
  color: #b45309;
  font-size: 14px;
  line-height: 1.6;
}

.records-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-height: 420px;
  overflow-y: auto;
  padding-right: 4px;
  scrollbar-width: none;
}

.records-list::-webkit-scrollbar {
  display: none;
}

.record-item {
  padding-bottom: 14px;
  border-bottom: 1px dashed #e2e8f0;
}

.record-item:last-child {
  padding-bottom: 0;
  border-bottom: 0;
}

.record-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
  font-size: 12px;
}

.record-name {
  font-weight: 700;
  color: #334155;
}

.record-chip,
.record-stage {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 24px;
  padding: 0 10px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.record-stage {
  border: 1px solid #e2e8f0;
  background: #f8fafc;
  color: #475569;
}

.record-time {
  margin-left: auto;
  color: #94a3b8;
}

.record-success {
  border: 1px solid #bbf7d0;
  background: #f0fdf4;
  color: #16a34a;
}

.record-return {
  border: 1px solid #fde68a;
  background: #fffbeb;
  color: #d97706;
}

.record-reject {
  border: 1px solid #fecaca;
  background: #fef2f2;
  color: #ef4444;
}

.record-info {
  border: 1px solid #cbd5e1;
  background: #f8fafc;
  color: #64748b;
}

.record-pending {
  border: 1px dashed #cbd5e1;
  background: #f8fafc;
  color: #94a3b8;
}

.record-default {
  border: 1px solid #e2e8f0;
  background: #f8fafc;
  color: #64748b;
}

.record-comment {
  margin: 0;
  color: #64748b;
  font-size: 12px;
  line-height: 1.7;
}

.empty-records {
  padding: 28px 0;
  color: #94a3b8;
  font-size: 14px;
  text-align: center;
}

.publishing-dialog {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 24px 0;
}

.publishing-dialog p {
  margin: 0;
  color: #334155;
  font-size: 16px;
  font-weight: 500;
}

@media (max-width: 1200px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }

  .side-panel {
    position: static;
    max-height: none;
    overflow: visible;
  }
}

@media (max-width: 768px) {
  .audit-detail-page {
    padding: 12px;
  }

  .article-panel,
  .panel-card {
    padding: 18px;
  }

  .article-panel-header h1 {
    font-size: 24px;
  }

  .annotation-tooltip {
    width: calc(100% - 16px);
  }

  .action-buttons,
  .return-level-row {
    grid-template-columns: 1fr;
  }

  .return-workflow-head {
    flex-direction: column;
  }
}
</style>
