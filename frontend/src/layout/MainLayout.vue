<template>
  <div @keydown.esc="mobileNavOpen = false" class="main-layout flex h-screen w-full overflow-hidden bg-slate-50 dark:bg-slate-900">
    <aside id="main-navigation" class="main-sidebar flex w-[280px] shrink-0 flex-col justify-between border-r border-slate-200 bg-white px-5 pt-6 pb-7 dark:border-slate-800 dark:bg-slate-950" :class="{ 'mobile-open': mobileNavOpen }">
      <button type="button" class="mobile-nav-close" aria-label="关闭导航" @click="mobileNavOpen = false">×</button>
      <div class="flex min-h-0 flex-1 flex-col">
        <div class="flex cursor-pointer items-center gap-3 px-1 pb-10" @click="$router.push('/')">
          <img class="h-10 w-10 object-contain drop-shadow-sm" src="@/assets/logo.gif" :alt="`${platformName} logo`" />
          <span class="whitespace-nowrap text-lg font-extrabold text-slate-900 dark:text-slate-100">{{ platformName }}</span>
        </div>

        <nav class="flex-1 space-y-3 overflow-y-auto" @click="mobileNavOpen = false">
          <router-link v-if="showAdminMenus" to="/web/dashboard" class="nav-item" active-class="active">
            <Home class="mr-3 h-5 w-5" />
            <span>数据看板</span>
          </router-link>

          <router-link v-if="showStudentBaseMenus" to="/web/home" class="nav-item" active-class="active">
            <Home class="mr-3 h-5 w-5" />
            <span>首页</span>
          </router-link>

          <router-link v-if="showAnnouncementBeforeDynamicsMenu" :to="announcementRoute" class="nav-item" active-class="active">
            <MessageSquare class="mr-3 h-5 w-5" />
            <span>平台公告</span>
            <span
              v-if="!showAdminMenus && platformAnnouncementUnreadCount > 0"
              class="ml-auto flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-red-500 px-1 text-[11px] font-bold leading-none text-white shadow-sm"
            >
              {{ platformAnnouncementUnreadCount > 99 ? '99+' : platformAnnouncementUnreadCount }}
            </span>
          </router-link>

          <router-link v-if="showStudentDynamicsMenu" to="/web/dynamics" class="nav-item" active-class="active">
            <Compass class="mr-3 h-5 w-5" />
            <span>实习动态</span>
          </router-link>

          <router-link v-if="showStudentAnnouncementAfterDynamicsMenu" :to="announcementRoute" class="nav-item" active-class="active">
            <MessageSquare class="mr-3 h-5 w-5" />
            <span>平台公告</span>
            <span
              v-if="platformAnnouncementUnreadCount > 0"
              class="ml-auto flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-red-500 px-1 text-[11px] font-bold leading-none text-white shadow-sm"
            >
              {{ platformAnnouncementUnreadCount > 99 ? '99+' : platformAnnouncementUnreadCount }}
            </span>
          </router-link>

          <router-link v-if="showTeacherDynamicsMenu" to="/web/dynamics" class="nav-item" active-class="active">
            <Compass class="mr-3 h-5 w-5" />
            <span>实习动态</span>
          </router-link>

          <router-link v-if="showSubmitMenu" to="/web/submit" class="nav-item" active-class="active">
            <Edit3 class="mr-3 h-5 w-5" />
            <span>我的投稿</span>
          </router-link>

          <router-link v-if="showSensitiveMenu" to="/web/sensitive-words" class="nav-item" active-class="active">
            <AlertTriangle class="mr-3 h-5 w-5" />
            <span>敏感词库</span>
          </router-link>

          <router-link v-if="showContentMenu" to="/web/content" class="nav-item" active-class="active">
            <Library class="mr-3 h-5 w-5" />
            <span>内容运营</span>
          </router-link>

          <router-link v-if="showAuditMenu" to="/web/audit" class="nav-item" active-class="active" @click="acknowledgeAuditReminders">
            <div class="flex items-center">
              <FileCheck class="mr-3 h-5 w-5" />
              <span>稿件审核</span>
            </div>
            <span
              v-if="pendingAuditCount > 0"
              class="ml-auto flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-red-500 px-1 text-[11px] font-bold leading-none text-white shadow-sm"
            >
              {{ pendingAuditCount > 99 ? '99+' : pendingAuditCount }}
            </span>
          </router-link>

          <router-link v-if="showAdminMenus" to="/web/teams" class="nav-item" active-class="active">
            <Settings class="mr-3 h-5 w-5" />
            <span>分队管理</span>
          </router-link>

          <router-link v-if="showAdminMenus" to="/web/users" class="nav-item" active-class="active">
            <User class="mr-3 h-5 w-5" />
            <span>用户管理</span>
          </router-link>

          <router-link v-if="showMaterialSubmitMenus" to="/web/materials/micro" class="nav-item" active-class="active">
            <MessageSquare class="mr-3 h-5 w-5" /><span>微言实习</span>
          </router-link>
          <router-link v-if="showMaterialSubmitMenus" to="/web/materials/light" class="nav-item" active-class="active">
            <Images class="mr-3 h-5 w-5" /><span>光影实习</span>
          </router-link>
          <router-link v-if="showAdminMenus" to="/web/materials/inbox" class="nav-item" active-class="active">
            <Inbox class="mr-3 h-5 w-5" /><span>实习素材收件箱</span>
          </router-link>

          <router-link v-if="showStudentManagementMenu" to="/web/students" class="nav-item" active-class="active">
            <User class="mr-3 h-5 w-5" />
            <span>学生管理</span>
          </router-link>

          <router-link v-if="showAdminMenus" to="/web/audit-permissions" class="nav-item" active-class="active">
            <ShieldCheck class="mr-3 h-5 w-5" />
            <span>审核权限配置</span>
          </router-link>

          <router-link v-if="showAdminMenus" to="/web/settings" class="nav-item" active-class="active">
            <Settings class="mr-3 h-5 w-5" />
            <span>系统设置</span>
          </router-link>

          <router-link v-if="showStudentBaseMenus" to="/web/my-team" class="nav-item" active-class="active">
            <GraduationCap class="mr-3 h-5 w-5" />
            <span>我的分队</span>
          </router-link>

        </nav>
      </div>

      <div class="mt-4 px-2">
        <div class="flex flex-col rounded-xl border border-slate-200 bg-slate-50 p-4 dark:border-slate-800 dark:bg-slate-900">
          <!-- 暂停左下角颜色选择入口；恢复时同时取消下方组件导入的注释。 -->
          <!-- <ThemePicker /> -->
          <router-link @click="mobileNavOpen = false" v-if="showStudentBaseMenus" to="/web/profile" class="mb-2 flex items-center gap-3 rounded-lg px-1 py-1 hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="查看和编辑个人资料">
            <div class="mt-4 mb-3 flex items-center gap-3">
              <div class="relative">
                <Avatar class="h-10 w-10 border border-slate-200 dark:border-slate-700">
                  <AvatarImage :src="profileAvatar" />
                  <AvatarFallback class="bg-primary/10 font-semibold text-primary">{{ profileInitial }}</AvatarFallback>
                </Avatar>
                <div
                  class="absolute -top-2 -left-3 z-10 truncate rounded-md border border-primary/30 bg-white px-1.5 py-0.5 text-[10px] font-bold leading-none whitespace-nowrap text-primary shadow-sm dark:bg-slate-900"
                  :title="profileRole"
                >
                  {{ profileRole }}
                </div>
              </div>
              <div class="min-w-0 flex-1">
                <div class="truncate text-[15px] font-extrabold text-slate-900 dark:text-slate-100" :title="profileName">
                  {{ profileName }}
                </div>
                <span class="mt-1 block text-xs text-primary">个人资料</span>
                <div class="mt-1 flex flex-wrap gap-1">
                  <div
                    v-if="auditRoleNames.length > 0"
                    class="inline-block truncate rounded-full border border-emerald-500/30 bg-emerald-500/5 px-2 py-0.5 text-[11px] leading-tight font-medium text-emerald-600 dark:text-emerald-500"
                    :title="'审核身份：' + auditRoleNames.join(', ')"
                  >
                    审核身份：{{ auditRoleNames.join(', ') }}
                  </div>
                </div>
              </div>
            </div>
          </router-link>

          <div class="border-t border-slate-200 pt-3 dark:border-slate-800">
            <button
              @click="startWechatBinding"
              :title="isMiniChannel ? '绑定微信小程序' : '绑定微信公众号'"
              class="mb-1 flex w-full items-center justify-center gap-2 rounded-lg px-2 py-2 text-[13px] font-semibold text-emerald-600 transition-colors hover:bg-emerald-50 dark:hover:bg-emerald-900/30"
            >
              <Smartphone v-if="isMiniChannel" class="h-4 w-4" />
              <MessageSquare v-else class="h-4 w-4" />
              <span>
                {{
                  wechatBound
                    ? (isMiniChannel ? '重新绑定小程序' : '重新绑定微信')
                    : (isMiniChannel ? '绑定微信小程序' : '绑定微信公众号')
                }}
              </span>
            </button>

            <button
              @click="logout"
              title="退出登录"
              class="flex w-full items-center justify-center gap-2 rounded-lg px-2 py-2 text-sm font-semibold text-slate-500 transition-colors hover:bg-red-50 hover:text-red-500 dark:hover:bg-red-950/30"
            >
              <LogOut class="h-4 w-4" />
              <span>退出登录</span>
            </button>
          </div>
        </div>
      </div>
    </aside>

    <div v-if="mobileNavOpen" class="mobile-nav-backdrop" aria-hidden="true" @click="mobileNavOpen = false"></div>
    <main class="main-content no-scrollbar min-w-0 flex-1 overflow-y-auto px-12 pt-7 pb-4">
      <button type="button" class="mobile-menu-button" aria-label="打开导航" aria-controls="main-navigation" :aria-expanded="mobileNavOpen" @click="mobileNavOpen = true">菜单</button>
      <router-view :key="$route.fullPath" />
    </main>

    <div v-if="bindDialogVisible" class="fixed inset-0 z-[9999] flex items-center justify-center bg-black/50">
      <div class="w-[320px] rounded-xl bg-white p-8 text-center shadow-xl">
        <h3 class="mt-0 text-lg font-bold text-slate-900">请使用微信扫码绑定</h3>
        <p class="mb-4 text-sm text-slate-500">
          {{ isMiniChannel ? '扫码打开小程序绑定以接收订阅消息' : '关注公众号并绑定账号以接收最新审核通知' }}
        </p>
        <div
          v-if="!qrUrl"
          class="mx-auto flex h-[220px] w-[220px] items-center justify-center rounded-lg bg-slate-50 text-slate-400"
        >
          加载中...
        </div>
        <img v-else :src="qrUrl" alt="WeChat QR Code" class="mx-auto block h-[220px] w-[220px]" />
        <div class="mt-6">
          <button
            @click="closeWechatBindingDialog"
            class="w-full rounded-lg bg-slate-100 py-2 font-medium text-slate-700 transition-colors hover:bg-slate-200"
          >
            关闭
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  AlertTriangle,
  Compass,
  Edit3,
  FileCheck,
  GraduationCap,
  Home,
  Images,
  Inbox,
  Library,
  LogOut,
  MessageSquare,
  Settings,
  ShieldCheck,
  Smartphone,
  User,
} from 'lucide-vue-next'
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar'
import { toast } from '@/lib/toast'
import { adminAuthApi, userAuthApi, type AuthUserInfo } from '@/api/auth'
import { adminContentApi, userContentApi } from '@/api/content'
import { useUserStore } from '@/store/user'
import { getAuditPermissions } from '@/api/auditPermission'
import { clearSession } from '@/utils/session'
// 左下角颜色选择入口暂时停用，保留组件以便恢复。
// import ThemePicker from '@/components/ThemePicker.vue'

const router = useRouter()
const userStore = useUserStore()
const mobileNavOpen = ref(false)

const platformAnnouncementUnreadCount = ref(0)
const pendingAuditCount = ref(0)
const pendingAuditIds = ref<number[]>([])
const currentUser = computed<Partial<AuthUserInfo>>(() => userStore.identity ?? {})
const wechatBound = computed(() => currentUser.value.wechat_bound ?? false)
const isMiniChannel = computed(() => currentUser.value.notification_channel === 'mini')
const profileAvatar = computed(() => currentUser.value.avatar_url?.trim() || '')
const profileName = computed(() => currentUser.value.nickname?.trim() || currentUser.value.username?.trim() || '用户')
const profileRole = computed(() => currentUser.value.role_name?.trim() || '用户')
const profileInitial = computed(() => profileName.value.slice(0, 1).toUpperCase())

const showAdminMenus = computed(() => userStore.isLoggedIn && userStore.isAdmin)
const showTeacherMenus = computed(() => userStore.isLoggedIn && userStore.isTeacher)
const showStudentManagementMenu = computed(() => userStore.isLoggedIn && ['TEACHER', 'INSTRUCTOR'].includes(userStore.roleCode))
const showMaterialSubmitMenus = computed(() => userStore.isLoggedIn && ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN', 'TEACHER', 'INSTRUCTOR'].includes(userStore.roleCode))
const showStudentMenusOnly = computed(() => userStore.isLoggedIn && userStore.isStudent)
const showStudentBaseMenus = computed(() => userStore.isLoggedIn && (userStore.isStudent || userStore.isTeacher))
const showStudentDynamicsMenu = computed(() => showAdminMenus.value || showStudentMenusOnly.value)
const showTeacherDynamicsMenu = computed(() => showTeacherMenus.value)
const showAuditMenu = computed(() => userStore.isLoggedIn && auditRoleNames.value.length > 0)
const showContentMenu = computed(() => showAdminMenus.value)
const showSensitiveMenu = computed(() => showAdminMenus.value)
const showSubmitMenu = computed(() => userStore.isLoggedIn && (userStore.isAdmin || userStore.isStudent || userStore.isTeacher))
const showAnnouncementMenu = computed(() => userStore.isLoggedIn)
const showAnnouncementBeforeDynamicsMenu = computed(() => showAnnouncementMenu.value && !showStudentMenusOnly.value)
const showStudentAnnouncementAfterDynamicsMenu = computed(() => showAnnouncementMenu.value && showStudentMenusOnly.value)
const announcementRoute = computed(() => (showAdminMenus.value ? '/web/platform-announcements' : '/web/announcements'))
const platformName = '宣传管理平台'
const auditRoleNames = ref<string[]>([])
const auditRoleMap: Record<number, string> = {
  0: 'AI审核',
  1: '分队宣传员',
  2: '驻县教师',
  3: '中心宣传员',
  4: '新闻宣传负责人',
  5: '中心负责人',
}

const logout = async () => {
  try {
    await adminAuthApi.logout().catch(() => undefined)
  } finally {
    clearSession()
    userStore.clearIdentity()
    toast.success('已退出登录')
    router.push('/login')
  }
}

const fetchPlatformAnnouncementUnreadCount = async () => {
  if (!userStore.isLoggedIn || showAdminMenus.value) {
    platformAnnouncementUnreadCount.value = 0
    return
  }

  try {
    const result = await userContentApi.platformAnnouncements({
      page_no: 1,
      page_size: 1,
      unread_only: true,
    })
    platformAnnouncementUnreadCount.value = Number(result.total || 0)
  } catch (error) {
    console.error('Failed to fetch unread platform announcements', error)
  }
}

const fetchAuditRoles = async () => {
  if (!userStore.isLoggedIn || !userStore.identity?.id) return
  try {
    const res: any = await getAuditPermissions(userStore.identity.id)
    const permissions = res.items || res.data?.data || res.data || []
    if (Array.isArray(permissions)) {
      const levels = Array.from(new Set(permissions.map((p: any) => p.audit_level)))
      auditRoleNames.value = levels
        .map((level: any) => auditRoleMap[level as number])
        .filter(Boolean)
        .sort()
    }
  } catch (error) {
    console.error('Failed to fetch audit permissions', error)
  }
}

const fetchPendingAuditCount = async () => {
  if (!showAuditMenu.value) {
    pendingAuditCount.value = 0
    return
  }
  try {
    const result = await adminContentApi.auditTodos({ page_no: 1, page_size: 500 })
    const currentIds = result.items.map(item => Number(item.id)).filter(id => Number.isFinite(id) && id > 0)
    pendingAuditIds.value = currentIds
    const storageKey = `hebtu-seen-audit-todos-${userStore.identity?.id || 'anonymous'}`
    let seenIds = new Set<number>()
    try {
      const saved = JSON.parse(localStorage.getItem(storageKey) || '[]')
      if (Array.isArray(saved)) seenIds = new Set(saved.map(Number).filter(Number.isFinite))
    } catch {
      // Ignore invalid legacy reminder data.
    }
    const currentIdSet = new Set(currentIds)
    const retainedSeenIds = [...seenIds].filter(id => currentIdSet.has(id))
    localStorage.setItem(storageKey, JSON.stringify(retainedSeenIds))
    pendingAuditCount.value = currentIds.filter(id => !seenIds.has(id)).length
  } catch (error) {
    console.error('Failed to fetch pending audit count', error)
  }
}

const acknowledgeAuditReminders = () => {
  const storageKey = `hebtu-seen-audit-todos-${userStore.identity?.id || 'anonymous'}`
  localStorage.setItem(storageKey, JSON.stringify(pendingAuditIds.value))
  pendingAuditCount.value = 0
}

const handlePlatformAnnouncementUnreadChange = (event: Event) => {
  const detail = (event as CustomEvent<{ count?: number }>).detail
  if (typeof detail?.count === 'number') {
    platformAnnouncementUnreadCount.value = detail.count
  } else {
    void fetchPlatformAnnouncementUnreadCount()
  }
}

const handleAuditTodosChange = () => {
  void fetchPendingAuditCount()
}

const bindDialogVisible = ref(false)
const qrUrl = ref('')
let eventSource: EventSource | null = null
let bindRequestVersion = 0

const startWechatBinding = async () => {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  const requestVersion = ++bindRequestVersion
  bindDialogVisible.value = true
  qrUrl.value = ''
  try {
    const res = isMiniChannel.value ? await userAuthApi.getMiniBindQrCode() : await userAuthApi.getBindQrCode()
    if (requestVersion !== bindRequestVersion || !bindDialogVisible.value) return
    const nextQrUrl = res?.qrUrl || res?.qrCode
    if (res && nextQrUrl) {
      qrUrl.value = nextQrUrl
      const sceneId = res.sceneId
      const streamEndpoint = isMiniChannel.value ? '/user/mini/bind-stream' : '/user/wechat/bind-stream'
      eventSource = new EventSource(`${streamEndpoint}?sceneId=${sceneId}`)
      eventSource.addEventListener('success', () => {
        toast.success('微信绑定成功')
        closeWechatBindingDialog()
        userAuthApi.me().then(user => {
          userStore.setIdentity(user)
        })
      })
      eventSource.addEventListener('error', (event: any) => {
        if (event.data) {
          toast.error(event.data)
          closeWechatBindingDialog()
        }
      })
      eventSource.onerror = (event) => {
        console.error('SSE Error', event)
        if (requestVersion !== bindRequestVersion) return
        closeWechatBindingDialog()
        toast.error('微信绑定连接中断，请稍后重试')
      }
    } else {
      closeWechatBindingDialog()
      toast.error('未能获取微信绑定二维码，请稍后重试')
    }
  } catch (error) {
    console.error('Failed to get QR code', error)
    if (requestVersion === bindRequestVersion) closeWechatBindingDialog()
  }
}

const closeWechatBindingDialog = () => {
  bindRequestVersion += 1
  bindDialogVisible.value = false
  qrUrl.value = ''
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
}

onMounted(() => {
  void fetchPlatformAnnouncementUnreadCount()
  void fetchAuditRoles().then(() => fetchPendingAuditCount())
  window.addEventListener('platform-announcement-unread-change', handlePlatformAnnouncementUnreadChange)
  window.addEventListener('audit-todos-change', handleAuditTodosChange)
})

onBeforeUnmount(() => {
  closeWechatBindingDialog()
  window.removeEventListener('platform-announcement-unread-change', handlePlatformAnnouncementUnreadChange)
  window.removeEventListener('audit-todos-change', handleAuditTodosChange)
})
</script>

<style scoped>
.no-scrollbar::-webkit-scrollbar {
  display: none;
}

.no-scrollbar {
  -ms-overflow-style: none;
  scrollbar-width: none;
}

.nav-item {
  @apply flex items-center h-[52px] px-4 rounded-xl text-slate-800 dark:text-slate-200 text-base font-semibold transition-all duration-200 select-none;
}

.nav-item:hover:not(.active) {
  @apply bg-primary/10 text-primary;
}

.nav-item.active {
  @apply bg-gradient-to-br from-primary to-primary/80 text-white shadow-[0_10px_22px_rgba(var(--primary),0.3)];
}

.nav-item.active svg {
  @apply text-white;
}

.nav-item:hover:not(.active) svg {
  @apply text-primary;
}


.mobile-nav-close,
.mobile-menu-button,
.mobile-nav-backdrop { display: none; }

@media (max-width: 768px) {
  .mobile-nav-close { display: block; position: absolute; top: 20px; right: 8px; width: 40px; height: 40px; font-size: 24px; }
  .main-sidebar {
    position: fixed;
    inset: 0 auto 0 0;
    z-index: 60;
    width: min(280px, 84vw);
    visibility: hidden;
    transform: translateX(-105%);
    transition: transform 180ms ease;
    box-shadow: 12px 0 30px rgba(15, 23, 42, 0.16);
  }
  .main-sidebar.mobile-open { visibility: visible; transform: translateX(0); }
  .mobile-nav-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 50;
    border: 0;
    background: rgba(15, 23, 42, 0.45);
  }
  .main-content { padding: 64px 16px 16px; }
  .mobile-menu-button {
    display: inline-flex;
    position: fixed;
    top: 12px;
    left: 12px;
    z-index: 40;
    align-items: center;
    border: 1px solid #dbe3ea;
    border-radius: 8px;
    background: white;
    padding: 8px 12px;
    color: #334155;
    font-size: 14px;
    font-weight: 600;
    box-shadow: 0 2px 8px rgba(15, 23, 42, 0.08);
  }
}

</style>
