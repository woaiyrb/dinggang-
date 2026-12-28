import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { getAccessToken, getStoredUser } from '@/utils/session'
import { canAccessAudit, getDefaultRouteByRole, getRoleGroup, type RoleGroup } from '@/utils/roles'

const routeRoleRules: Array<{ pattern: RegExp; roles: RoleGroup[] }> = [
  {
    pattern: /^\/web\/(dashboard|roles|audit-permissions|platform-announcements|settings|backup|logs)(\/|$)/,
    roles: ['admin'],
  },
  {
    pattern: /^\/web\/(teams|users)$/,
    roles: ['admin'],
  },
  {
    pattern: /^\/web\/content(\/|$)/,
    roles: ['admin'],
  },
  {
    pattern: /^\/web\/audit(\/|$)/,
    roles: ['admin', 'teacher'],
  },
  {
    pattern: /^\/web\/sensitive-words(\/|$)/,
    roles: ['admin'],
  },
  {
    pattern: /^\/web\/submit(\/|$)/,
    roles: ['admin', 'student', 'teacher'],
  },
  {
    pattern: /^\/web\/profile(\/|$)/,
    roles: ['student', 'teacher'],
  },
]

const LoginView = () => import('@/views/Login.vue')

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    redirect: '/login',
  },
  {
    path: '/login',
    name: 'Login',
    component: LoginView,
    meta: { title: '登录' },
  },
  {
    path: '/web/login',
    name: 'WebLogin',
    component: LoginView,
    meta: { title: '登录' },
  },
  {
    path: '/web',
    component: () => import('@/layout/MainLayout.vue'),
    children: [
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '数据看板' } },
      { path: 'audit', name: 'AdminAudit', component: () => import('@/views/admin/Audit.vue'), meta: { title: '稿件审核' } },
      { path: 'audit-permissions', name: 'AuditPermissions', component: () => import('@/views/admin/AuditPermissions.vue'), meta: { title: '审核权限配置' } },
      { path: 'audit/:id', name: 'AdminAuditDetail', component: () => import('@/views/admin/AuditDetail.vue'), meta: { title: '稿件审核详情' } },
      { path: 'teams', name: 'AdminTeams', component: () => import('@/views/admin/Teams.vue'), meta: { title: '分队管理' } },
      { path: 'users', name: 'AdminUsers', component: () => import('@/views/admin/Users.vue'), meta: { title: '用户管理' } },
      { path: 'roles', name: 'AdminRoles', component: () => import('@/views/admin/Roles.vue'), meta: { title: '角色管理' } },
      { path: 'content', name: 'AdminContentOperations', component: () => import('@/views/admin/ContentOperations.vue'), meta: { title: '内容运营' } },
      { path: 'sensitive-words', name: 'AdminSensitiveWords', component: () => import('@/views/admin/SensitiveWords.vue'), meta: { title: '敏感词库' } },
      { path: 'platform-announcements', name: 'AdminPlatformAnnouncements', component: () => import('@/views/admin/PlatformAnnouncements.vue'), meta: { title: '平台公告' } },
      { path: 'msg-templates', redirect: '/web/platform-announcements' },
      { path: 'settings', name: 'AdminSettings', component: () => import('@/views/admin/Settings.vue'), meta: { title: '系统设置' } },
      { path: 'backup', name: 'AdminBackup', component: () => import('@/views/admin/Backup.vue'), meta: { title: '数据备份' } },
      { path: 'logs', name: 'AdminLogs', component: () => import('@/views/admin/Logs.vue'), meta: { title: '操作日志' } },
      { path: 'home', name: 'HomeIndex', component: () => import('@/views/user/Home.vue'), meta: { title: '首页' } },
      { path: 'dynamics', name: 'UserDynamics', component: () => import('@/views/user/Dynamics.vue'), meta: { title: '实习动态' } },
      { path: 'articles/favorites', redirect: '/web/favorites' },
      { path: 'articles/likes', redirect: '/web/likes' },
      { path: 'articles/history', redirect: '/web/history' },
      { path: 'articles/:id', name: 'UserArticleDetail', component: () => import('@/views/user/ArticleDetail.vue'), meta: { title: '投稿详情' } },
      { path: 'submit', name: 'UserSubmit', component: () => import('@/views/user/Submission.vue'), meta: { title: '发布稿件' } },
      { path: 'my-team', name: 'UserMyTeam', component: () => import('@/views/user/MyTeam.vue'), meta: { title: '我的分队' } },
      { path: 'teams/:id', name: 'UserTeamHome', component: () => import('@/views/user/MyTeam.vue'), meta: { title: '分队主页' } },
      { path: 'team-members', name: 'UserTeamMembers', component: () => import('@/views/user/TeamMembers.vue'), meta: { title: '分队成员' } },
      { path: 'students', name: 'TeacherStudents', component: () => import('@/views/teacher/Students.vue'), meta: { title: '学生管理' } },
      { path: 'materials/micro', name: 'UserMicroMaterials', component: () => import('@/views/user/InternshipMaterials.vue'), meta: { title: '微言实习', materialKind: 'MICRO' } },
      { path: 'materials/light', name: 'UserLightMaterials', component: () => import('@/views/user/InternshipMaterials.vue'), meta: { title: '光影实习', materialKind: 'LIGHT' } },
      { path: 'materials/inbox', name: 'AdminPracticeMaterials', component: () => import('@/views/admin/InternshipMaterials.vue'), meta: { title: '实习素材收件箱' } },
      { path: 'announcements', name: 'UserAnnouncements', component: () => import('@/views/user/PlatformAnnouncementsList.vue'), meta: { title: '平台公告' } },
      { path: 'latest-comments', name: 'UserLatestComments', component: () => import('@/views/user/LatestComments.vue'), meta: { title: '最新评论' } },
      { path: 'users/:id', name: 'UserPublicProfile', component: () => import('@/views/user/PublicProfile.vue'), meta: { title: '个人主页' } },
      { path: 'favorites', name: 'UserFavorites', component: () => import('@/views/user/ArticleCollectionList.vue'), meta: { title: '收藏夹', collectionMode: 'favorites' } },
      { path: 'likes', name: 'UserLikes', component: () => import('@/views/user/ArticleCollectionList.vue'), meta: { title: '我的点赞', collectionMode: 'likes' } },
      { path: 'history', name: 'UserHistory', component: () => import('@/views/user/ArticleCollectionList.vue'), meta: { title: '浏览历史', collectionMode: 'history' } },
      { path: 'profile', name: 'UserProfile', component: () => import('@/views/user/Profile.vue'), meta: { title: '个人资料' } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const token = getAccessToken()
  const user = token ? getStoredUser() : null
  const isLoginPage = to.path === '/login' || to.path === '/web/login'

  if (isLoginPage) {
    return user ? getDefaultRouteByRole(user.role_code) : true
  }

  if (!to.path.startsWith('/web')) {
    return true
  }

  if (!user) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }

  if (/^\/web\/students(\/|$)/.test(to.path)) {
    return ['TEACHER', 'INSTRUCTOR'].includes(user.role_code) ? true : getDefaultRouteByRole(user.role_code)
  }

  if (/^\/web\/materials\/inbox(\/|$)/.test(to.path)) {
    return ['ADMIN', 'SYSTEM_ADMIN'].includes(user.role_code) ? true : getDefaultRouteByRole(user.role_code)
  }
  if (/^\/web\/materials\/(micro|light)(\/|$)/.test(to.path)) {
    return ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN', 'TEACHER', 'INSTRUCTOR'].includes(user.role_code) ? true : getDefaultRouteByRole(user.role_code)
  }

  const matchedRule = routeRoleRules.find(rule => rule.pattern.test(to.path))
  if (!matchedRule) {
    return true
  }

  const roleGroup = getRoleGroup(user.role_code)
  if (/^\/web\/audit(\/|$)/.test(to.path)) {
    return canAccessAudit(user.role_code) ? true : getDefaultRouteByRole(user.role_code)
  }

  if (matchedRule.roles.includes(roleGroup)) {
    return true
  }

  return getDefaultRouteByRole(user.role_code)
})

export default router
