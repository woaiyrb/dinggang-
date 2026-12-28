<template>
  <div class="settings-container">
    <PageHeader
      title="系统设置"
      subtitle="配置当前前端已接入的主题能力，并管理已有通知相关入口。"
    />

    <div class="settings-grid mt-20">
      <Card class="settings-card border-none rounded-[18px]">
        <CardHeader class="flex flex-row items-center gap-[10px] font-bold text-[15px] text-[#303133]">
          <Brush class="w-[18px] h-[18px]" :style="{ color: primaryColor }" />
          <span>主题设置</span>
        </CardHeader>
        <CardContent>
          <div class="grid gap-2">
            <Label>平台主题色</Label>
            <div class="theme-row flex items-center gap-3">
              <input
                type="color"
                v-model="primaryColor"
                class="h-10 w-14 rounded-md border border-input bg-background px-1 py-1 cursor-pointer"
                @change="handleThemeChange"
              />
              <Input v-model="primaryColor" class="max-w-[180px]" @change="handleThemeInput" />
            </div>
          </div>

          <div class="color-presets flex flex-wrap gap-3 my-[6px] mb-[22px]">
            <button
              v-for="color in predefineColors"
              :key="color"
              type="button"
              class="color-swatch"
              :class="{ active: color === primaryColor }"
              :style="{ backgroundColor: color }"
              :aria-label="`选择主题色 ${color}`"
              @click="themeStore.setPrimaryColor(color)"
            />
          </div>

          <div
            class="flex items-center gap-[14px] p-4 border rounded-[10px]"
            :style="{ borderColor: `${primaryColor}33` }"
          >
            <span
              class="w-[34px] h-[34px] rounded-full flex-shrink-0"
              :style="{ backgroundColor: primaryColor }"
            ></span>
            <div>
              <div class="font-bold text-sm text-[#303133]">当前主题色</div>
              <div class="mt-1 text-xs text-[#909399]">{{ primaryColor }}</div>
            </div>
          </div>
        </CardContent>
      </Card>

      <Card class="settings-card border-none rounded-[18px]">
        <CardHeader class="flex flex-row items-center gap-[10px] font-bold text-[15px] text-[#303133]">
          <Bell class="w-[18px] h-[18px]" :style="{ color: primaryColor }" />
          <span>通知设置</span>
        </CardHeader>
        <CardContent>
          <div class="grid gap-4">
            <div class="grid gap-2">
              <Label>微信通知渠道</Label>
              <div class="flex items-center gap-3">
                <button
                  type="button"
                  class="channel-option"
                  :class="{ active: notificationChannel === 'oa' }"
                  @click="setNotificationChannel('oa')"
                >
                  <MessageSquare class="w-4 h-4 mr-1.5" />
                  <span>公众号模板消息</span>
                </button>
                <button
                  type="button"
                  class="channel-option"
                  :class="{ active: notificationChannel === 'mini' }"
                  @click="setNotificationChannel('mini')"
                >
                  <Smartphone class="w-4 h-4 mr-1.5" />
                  <span>小程序订阅消息</span>
                </button>
              </div>
              <p class="text-xs text-[#909399] mt-1">
                切换后用户需重新绑定对应渠道的微信账号才能接收通知
              </p>
            </div>

            <div class="border-t border-[#edf0f4] pt-3">
              <button
                type="button"
                class="notice-item"
                @click="router.push('/web/platform-announcements')"
              >
                <span
                  class="notice-icon"
                  :style="{ color: primaryColor, backgroundColor: `${primaryColor}14` }"
                >
                  <MessageSquare class="w-[18px] h-[18px]" />
                </span>
                <span class="notice-copy">
                  <strong>平台公告</strong>
                <small>发布和维护首页展示的平台公告</small>
                </span>
                <ArrowRight class="w-4 h-4 ml-auto text-[#b4bac5]" />
              </button>

            </div>
          </div>
        </CardContent>
      </Card>

      <Card class="settings-card border-none rounded-[18px] carousel-card">
        <CardHeader class="flex flex-row items-center gap-[10px] font-bold text-[15px] text-[#303133]">
          <ImageIcon class="w-[18px] h-[18px]" :style="{ color: primaryColor }" />
          <span>首页轮播图</span>
          <Button variant="outline" size="sm" class="ml-auto" @click="addCarouselSlide">
            新增
          </Button>
        </CardHeader>
        <CardContent>
          <div class="grid gap-4">
            <div
              v-for="(slide, index) in carouselSlides"
              :key="slide.localId"
              class="carousel-item"
              :class="{
                dragging: draggingSlideId === slide.localId,
                'drop-target': dragOverSlideId === slide.localId && draggingSlideId !== slide.localId,
              }"
              @dragenter.prevent="handleDragOver(index)"
              @dragover.prevent="handleDragOver(index)"
              @drop.prevent="handleDrop(index)"
            >
              <button
                type="button"
                class="drag-handle"
                :draggable="!savingCarousel"
                title="拖动排序"
                :aria-label="`拖动第 ${index + 1} 张轮播图排序`"
                @dragstart="handleDragStart(index, $event)"
                @dragend="handleDragEnd"
              >
                <GripVertical class="w-5 h-5" />
                <span class="order-badge">{{ index + 1 }}</span>
              </button>
              <div class="carousel-preview">
                <img v-if="slide.image_url" :src="slide.image_url" alt="轮播图预览" />
                <div v-else class="preview-empty">
                  <ImageIcon class="w-[28px] h-[28px] text-[#c0c4cc]" />
                </div>
              </div>
              <div class="min-w-0 grid gap-3">
                <div class="grid gap-2">
                  <Label>标题</Label>
                  <Input v-model="slide.title" maxlength="40" placeholder="首页轮播标题" />
                </div>
                <div class="grid gap-2">
                  <Label>副标题</Label>
                  <Input v-model="slide.subtitle" maxlength="80" placeholder="用于展示在标题下方" />
                </div>
                <div class="grid gap-2">
                  <Label>轮播图片</Label>
                  <div class="flex flex-wrap items-center gap-[10px]">
                    <Button
                      variant="outline"
                      :disabled="uploadingSlideId === slide.localId"
                      @click="triggerFileUpload(slide.localId)"
                    >
                      <Upload v-if="uploadingSlideId !== slide.localId" class="w-4 h-4 mr-1" />
                      <Loader2 v-else class="w-4 h-4 mr-1 animate-spin" />
                      选择上传
                    </Button>
                    <Button
                      v-if="slide.image_url"
                      variant="ghost"
                      class="text-red-600 hover:text-red-700 h-auto px-0"
                      :disabled="uploadingSlideId === slide.localId"
                      @click="clearCarouselImage(slide)"
                    >
                      移除图片
                    </Button>
                    <span class="text-xs text-[#909399]">支持 JPG、PNG、WebP，大小不超过 5MB</span>
                  </div>
                </div>
              </div>
              <Button
                variant="outline"
                size="sm"
                class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700 mt-[30px]"
                @click="removeCarouselSlide(index)"
              >
                删除
              </Button>
            </div>

            <div
              v-if="!carouselSlides.length"
              class="flex flex-col items-center justify-center py-12 text-muted-foreground"
            >
              <ImageIcon class="w-10 h-10 mb-3 opacity-40" />
              <span class="text-sm">暂无轮播图配置</span>
            </div>
          </div>
          <input
            ref="fileInputRef"
            type="file"
            accept="image/png,image/jpeg,image/webp"
            class="hidden"
            @change="handleFileSelected"
          />
          <div class="flex justify-end mt-[18px]">
            <Button :disabled="savingCarousel" @click="saveCarouselSlides">
              <Loader2 v-if="savingCarousel" class="w-4 h-4 mr-1 animate-spin" />
              保存轮播图
            </Button>
          </div>
        </CardContent>
      </Card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { ArrowRight, Bell, Brush, MessageSquare, Upload, ImageIcon, Loader2, GripVertical, Smartphone } from 'lucide-vue-next'
import { useThemeStore } from '@/store/theme'
import { adminContentApi, type SystemSettingInfo } from '@/api/content'
import { adminFoundationApi } from '@/api/adminFoundation'
import { toast } from '@/lib/toast'
import { adminAuthApi } from '@/api/auth'
import { useUserStore } from '@/store/user'
import PageHeader from '@/components/PageHeader.vue'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

const CAROUSEL_SETTING_KEY = 'site.carousel.slides'

type CarouselSlideForm = {
  localId: string
  title: string
  subtitle: string
  image_url: string
  sort_no: number
}

const NOTIFICATION_CHANNEL_KEY = 'notification.channel'

const router = useRouter()
const themeStore = useThemeStore()
const userStore = useUserStore()
const { primaryColor } = storeToRefs(themeStore)
const notificationChannel = ref('oa')
const savingChannel = ref(false)
const carouselSlides = ref<CarouselSlideForm[]>([])
const savingCarousel = ref(false)
const uploadingSlideId = ref('')
const currentUploadSlideId = ref('')
const fileInputRef = ref<HTMLInputElement | null>(null)
const draggingSlideId = ref('')
const dragOverSlideId = ref('')

const predefineColors = [
  '#2ecc71',
  '#3498db',
  '#f1c40f',
  '#e74c3c',
  '#0f766e',
  '#6366f1',
  '#0f172a',
]

const handleThemeChange = () => {
  themeStore.setPrimaryColor(primaryColor.value)
}

const handleThemeInput = () => {
  if (/^#[0-9a-fA-F]{6}$/.test(primaryColor.value)) {
    themeStore.setPrimaryColor(primaryColor.value)
  }
}

const createCarouselSlide = (data: Partial<CarouselSlideForm> = {}): CarouselSlideForm => ({
  localId: data.localId || `${Date.now()}-${Math.random().toString(16).slice(2)}`,
  title: data.title || '',
  subtitle: data.subtitle || '',
  image_url: data.image_url || '',
  sort_no: data.sort_no || carouselSlides.value.length + 1,
})

const settingKeyOf = (setting: SystemSettingInfo) => setting.setting_key || setting.settingKey || ''

const settingValueOf = (setting: SystemSettingInfo) =>
  setting.setting_value ?? setting.settingValue ?? ''

const parseCarouselSlides = (value: string | null | undefined) => {
  if (!value) return []
  try {
    const parsed = JSON.parse(value) as Array<Record<string, unknown>>
    if (!Array.isArray(parsed)) return []
    return parsed.map((item, index) =>
      createCarouselSlide({
        title: typeof item.title === 'string' ? item.title : '',
        subtitle: typeof item.subtitle === 'string' ? item.subtitle : '',
        image_url:
          typeof item.image_url === 'string'
            ? item.image_url
            : typeof item.imageUrl === 'string'
              ? item.imageUrl
              : '',
        sort_no: Number(item.sort_no || item.sortNo || index + 1),
      }),
    )
  } catch {
    return []
  }
}

const syncCarouselOrder = () => {
  carouselSlides.value.forEach((slide, index) => {
    slide.sort_no = index + 1
  })
}

const loadSettings = async () => {
  const settings = await adminContentApi.settings()
  const carouselSetting = settings.find(
    (setting) => settingKeyOf(setting) === CAROUSEL_SETTING_KEY,
  )
  carouselSlides.value = parseCarouselSlides(settingValueOf(carouselSetting || ({} as SystemSettingInfo)))
    .sort((a, b) => a.sort_no - b.sort_no)
  syncCarouselOrder()

  const channelSetting = settings.find(
    (setting) => settingKeyOf(setting) === NOTIFICATION_CHANNEL_KEY,
  )
  const channelValue = settingValueOf(channelSetting || ({} as SystemSettingInfo))
  if (channelValue === 'mini') {
    notificationChannel.value = 'mini'
  } else {
    notificationChannel.value = 'oa'
  }
}

const setNotificationChannel = async (channel: string) => {
  if (savingChannel.value || channel === notificationChannel.value) return
  savingChannel.value = true
  try {
    await adminContentApi.updateSettings({
      [NOTIFICATION_CHANNEL_KEY]: channel,
    })
    notificationChannel.value = channel
    toast.success(channel === 'mini' ? '已切换为小程序订阅消息通知' : '已切换为公众号模板消息通知')
    
    // 重新获取用户信息以更新通知渠道状态，触发 MainLayout 中的绑定按钮等切换
    adminAuthApi.me().then(user => {
      if (user) {
        userStore.setIdentity(user)
      }
    }).catch(e => console.error('更新用户信息失败', e))
  } catch {
    toast.error('通知渠道切换失败')
  } finally {
    savingChannel.value = false
  }
}

const addCarouselSlide = () => {
  carouselSlides.value.push(createCarouselSlide())
  syncCarouselOrder()
}

const removeCarouselSlide = (index: number) => {
  carouselSlides.value.splice(index, 1)
  syncCarouselOrder()
}

const handleDragStart = (index: number, event: DragEvent) => {
  if (savingCarousel.value) return

  const slide = carouselSlides.value[index]
  if (!slide) return

  draggingSlideId.value = slide.localId
  dragOverSlideId.value = slide.localId

  if (event.dataTransfer) {
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.dropEffect = 'move'
    event.dataTransfer.setData('text/plain', slide.localId)
  }
}

const handleDragOver = (targetIndex: number) => {
  if (!draggingSlideId.value) return

  dragOverSlideId.value = carouselSlides.value[targetIndex]?.localId || ''
}

const handleDragEnd = () => {
  draggingSlideId.value = ''
  dragOverSlideId.value = ''
}

const handleDrop = async (targetIndex: number) => {
  const sourceIndex = carouselSlides.value.findIndex((slide) => slide.localId === draggingSlideId.value)

  if (sourceIndex < 0 || sourceIndex === targetIndex) {
    handleDragEnd()
    return
  }

  const nextSlides = [...carouselSlides.value]
  const [movingSlide] = nextSlides.splice(sourceIndex, 1)
  nextSlides.splice(targetIndex, 0, movingSlide)
  carouselSlides.value = nextSlides
  syncCarouselOrder()
  handleDragEnd()

  await saveCarouselSlides({ successMessage: '轮播图排序已保存' })
}

const validateFile = (file: File): boolean => {
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    toast.warning('轮播图仅支持 JPG、PNG 或 WebP')
    return false
  }
  if (file.size / 1024 / 1024 > 5) {
    toast.warning('轮播图大小不能超过 5MB')
    return false
  }
  return true
}

const triggerFileUpload = (localId: string) => {
  currentUploadSlideId.value = localId
  fileInputRef.value?.click()
}

const handleFileSelected = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return

  const slide = carouselSlides.value.find((s) => s.localId === currentUploadSlideId.value)
  if (!slide) return

  if (!validateFile(file)) {
    target.value = ''
    return
  }

  uploadingSlideId.value = slide.localId
  try {
    const form = new FormData()
    form.append('file', file)
    form.append('biz_type', 'home-carousel')
    const result = await adminFoundationApi.uploadAttachment(form)
    slide.image_url = result.url
    toast.success('轮播图已上传')
  } finally {
    uploadingSlideId.value = ''
    target.value = ''
  }
}

const clearCarouselImage = (slide: CarouselSlideForm) => {
  slide.image_url = ''
}

type SaveCarouselOptions = {
  successMessage?: string
  silent?: boolean
}

const saveCarouselSlides = async (options: SaveCarouselOptions = {}) => {
  syncCarouselOrder()
  const payload = carouselSlides.value
    .map((slide, index) => ({
      title: slide.title.trim(),
      subtitle: slide.subtitle.trim(),
      image_url: slide.image_url.trim(),
      sort_no: index + 1,
      enabled: true,
    }))
    .filter((slide) => slide.image_url)

  savingCarousel.value = true
  try {
    await adminContentApi.updateSettings({
      [CAROUSEL_SETTING_KEY]: JSON.stringify(payload),
    })
    if (!options.silent) {
      toast.success(options.successMessage || '轮播图设置已保存')
    }
  } finally {
    savingCarousel.value = false
  }
}

const init = async () => {
  await loadSettings()
}

init()
</script>

<style scoped lang="scss">
.settings-container {
  .settings-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 20px;
  }

  .carousel-card {
    grid-column: 1 / -1;
  }

  .settings-card {
    border: none;
    border-radius: 12px;
  }

  .color-swatch {
    width: 32px;
    height: 32px;
    padding: 0;
    border: 2px solid #fff;
    border-radius: 50%;
    box-shadow: 0 0 0 1px #d9dee8;
    cursor: pointer;

    &.active {
      box-shadow: 0 0 0 3px var(--primary-color-light), 0 0 0 5px var(--primary-color-shadow);
    }
  }

  .channel-option {
    display: flex;
    align-items: center;
    padding: 10px 18px;
    border: 2px solid #edf0f4;
    border-radius: 10px;
    background: #fff;
    color: #606266;
    font-size: 14px;
    font-weight: 500;
    cursor: pointer;
    transition: all 0.18s ease;

    &:hover {
      border-color: var(--primary-color-border);
      background: var(--primary-panel-bg);
    }

    &.active {
      border-color: var(--primary-color);
      background: var(--primary-surface-bg);
      color: var(--primary-color);
      font-weight: 700;
    }
  }

  .notice-item {
    display: flex;
    align-items: center;
    width: 100%;
    padding: 14px;
    border: 1px solid #edf0f4;
    border-radius: 10px;
    background: var(--primary-surface-bg);
    cursor: pointer;
    text-align: left;

    &:hover {
      background: var(--primary-panel-bg);
      border-color: var(--primary-color-border);
    }

    .notice-icon {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 38px;
      height: 38px;
      border-radius: 10px;
      font-size: 18px;
      flex: 0 0 auto;
    }

    .notice-copy {
      display: flex;
      flex-direction: column;
      gap: 4px;
      min-width: 0;
      margin-left: 12px;

      strong {
        color: #303133;
        font-size: 14px;
      }

      small {
        color: #909399;
        font-size: 12px;
      }
    }
  }

  .carousel-item {
    display: grid;
    grid-template-columns: 48px 220px minmax(0, 1fr) auto;
    gap: 18px;
    align-items: start;
    padding: 16px;
    border: 1px solid #edf0f4;
    border-radius: 10px;
    background: var(--primary-surface-bg);
    transition: border-color 0.18s ease, box-shadow 0.18s ease, opacity 0.18s ease;

    &.dragging {
      opacity: 0.55;
      border-style: dashed;
    }

    &.drop-target {
      border-color: var(--primary-color-border);
      box-shadow: 0 0 0 3px var(--primary-color-shadow);
    }
  }

  .drag-handle {
    display: flex;
    width: 48px;
    min-height: 124px;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 0;
    border: 1px dashed #d9dee8;
    border-radius: 8px;
    background: #fff;
    color: #8a94a6;
    cursor: grab;
    user-select: none;

    &:hover {
      color: var(--primary-color);
      border-color: var(--primary-color-border);
      background: var(--primary-panel-bg);
    }

    &:active {
      cursor: grabbing;
    }
  }

  .order-badge {
    display: grid;
    width: 24px;
    height: 24px;
    place-items: center;
    border-radius: 50%;
    background: #f3f6fb;
    color: #606266;
    font-size: 12px;
    font-weight: 700;
  }

  .carousel-preview {
    width: 220px;
    height: 124px;
    overflow: hidden;
    border-radius: 8px;
    background: #f6f8fb;

    img,
    .preview-empty {
      width: 100%;
      height: 100%;
    }

    img {
      object-fit: cover;
    }

    .preview-empty {
      display: grid;
      place-items: center;
    }
  }

  .mt-20 {
    margin-top: 20px;
  }
}

@media (max-width: 960px) {
  .settings-container {
    .settings-grid {
      grid-template-columns: 1fr;
    }

    .carousel-item {
      grid-template-columns: 1fr !important;
    }

    .carousel-preview {
      width: 100%;
    }

    .drag-handle {
      width: 100%;
      min-height: 44px;
      flex-direction: row;
    }
  }
}
</style>
