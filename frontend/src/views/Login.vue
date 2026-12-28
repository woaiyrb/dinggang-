<template>
  <div class="login-page">
    <div class="scene-bg" aria-hidden="true"></div>
    <div class="sky-wash" aria-hidden="true"></div>

    <header class="login-header">
      <div class="brand-block">
        <img src="@/assets/logo.gif" alt="实习支教宣传平台 logo" />
        <div>
          <h1>实习支教宣传平台</h1>
          <p>青春不负，教育有为</p>
        </div>
      </div>
      <nav class="top-links">
        <button type="button" class="top-link" @click="loginHelp = 'help'"><span class="help-dot">?</span>帮助中心</button>
        <i></i>
        <button type="button" class="top-link" @click="loginHelp = 'language'">简体中文 <ChevronDown class="w-4 h-4 inline" /></button>
      </nav>
    </header>

    <main class="login-main">
      <section class="hero-copy">
        <div class="paper-plane" aria-hidden="true">
          <span></span>
        </div>
        <h2>
          <span>青春不负</span>
          <span>教育有为</span>
        </h2>
        <div class="brush">记录每一段实习支教成长</div>
        <p>集教学钻研、成长记录、行思分享、经典共享于一体的<br />实习支教宣传平台</p>
      </section>

      <section class="login-card">
        <img class="card-logo" src="@/assets/logo.gif" alt="实习支教宣传平台 logo" />
        <h3>欢迎登录</h3>
        <p class="card-subtitle">实习支教宣传平台</p>
        <span class="title-line"></span>

        <form @submit.prevent="handleLogin" class="login-form space-y-4">
          <div class="relative">
            <div class="absolute inset-y-0 left-0 flex items-center pl-4 pointer-events-none">
              <UserIcon class="w-6 h-6 text-slate-500" />
            </div>
            <Input
              v-model="loginForm.username"
              aria-label="用户名" autocomplete="username" placeholder="请输入用户名"
              class="pl-12 h-[72px] rounded-lg text-[20px] text-slate-800 shadow-[inset_0_0_0_1px_#d9e0e8]"
              @keydown.enter.prevent="focusPassword"
            />
          </div>
          <div class="relative">
            <div class="absolute inset-y-0 left-0 flex items-center pl-4 pointer-events-none">
              <Lock class="w-6 h-6 text-slate-500" />
            </div>
            <Input
              ref="passwordInput"
              v-model="loginForm.password"
              :type="showPassword ? 'text' : 'password'"
              aria-label="密码" autocomplete="current-password" placeholder="请输入密码"
              class="pl-12 pr-12 h-[72px] rounded-lg text-[20px] text-slate-800 shadow-[inset_0_0_0_1px_#d9e0e8]"
            />
            <button type="button" @click="showPassword = !showPassword" :aria-label="showPassword ? '隐藏密码' : '显示密码'" class="absolute inset-y-0 right-0 flex items-center pr-4 text-slate-500 hover:text-slate-700 focus-visible:outline-2">
              <Eye v-if="showPassword" class="w-5 h-5" />
              <EyeOff v-else class="w-5 h-5" />
            </button>
          </div>

          <div class="login-options flex items-center justify-between my-5 text-slate-500 text-[15px]">
            <div class="flex items-center space-x-2">
              <Checkbox id="remember" v-model:checked="loginForm.remember" />
              <Label for="remember" class="font-normal cursor-pointer">记住我（至登录失效）</Label>
            </div>
            <button type="button" class="text-[#315b7a] font-semibold" @click="loginHelp = 'password'">忘记密码?</button>
          </div>

          <button class="login-button flex items-center justify-center gap-4 w-full h-[72px] rounded-lg bg-[#315b7a] text-white text-[25px] font-black tracking-[8px] shadow-[0_14px_30px_rgba(49,91,122,0.24)] hover:brightness-110 transition-all" type="submit" :disabled="loginLoading">
            登录 <ArrowRight class="w-7 h-7" />
          </button>
        </form>

        <div class="browser-tip absolute inset-x-0 bottom-0 h-16 flex items-center justify-center gap-2 bg-[#f5f6f8] text-[#7b8492] text-[15px]">
          账号开通请联系学校管理员
        </div>
      </section>
    </main>

    <section class="feature-strip">
      <div v-for="item in features" :key="item.title" class="feature-item">
        <component :is="item.icon" class="w-10 h-10 mb-2" />
        <strong>{{ item.title }}</strong>
        <span>{{ item.desc }}</span>
      </div>
    </section>

    <div class="leaf leaf-a" aria-hidden="true"></div>
    <div class="leaf leaf-b" aria-hidden="true"></div>
    <div class="leaf leaf-c" aria-hidden="true"></div>
    <div class="heart-mark" aria-hidden="true">♡</div>
    <div class="bottom-wave" aria-hidden="true">
      <span class="people-line">♟ ♟ ♟ ♟ ♟</span>
    </div>

    <footer class="login-footer">
      <div class="footer-heart">♡</div>
      <div>
        <p>© 2026 实习支教宣传平台 版权所有</p>
      </div>
      <div>
        <p>技术支持：河北师范大学软件学院</p>
      </div>
    </footer>
    <dialog ref="helpDialog" class="login-help-backdrop" :aria-label="loginHelpTitle" @cancel.prevent="loginHelp = null" @click.self="loginHelp = null">
      <section class="login-help-panel">
        <button type="button" class="login-help-close" aria-label="关闭" @click="loginHelp = null">×</button>
        <h2>{{ loginHelpTitle }}</h2>
        <template v-if="loginHelp === 'password'">
          <p>请联系学校管理员核对账号并重置密码。重置后使用管理员提供的新密码登录。</p>
        </template>
        <template v-else-if="loginHelp === 'help'">
          <p>账号由学校管理员开通。登录遇到问题时，请先核对用户名和密码；仍无法登录，请联系学校管理员检查账号状态或重置密码。</p>
        </template>
        <template v-else>
          <p>当前页面使用简体中文，暂未提供其他语言版本。</p>
        </template>
        <button type="button" class="login-help-confirm" @click="loginHelp = null">我知道了</button>
      </section>
    </dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { clearSession } from '@/utils/session'
import { useRouter } from 'vue-router'
import { ChevronDown, Lock, ArrowRight, User as UserIcon, Eye, EyeOff, Image as ImageIcon, Library, PlaySquare, Star } from 'lucide-vue-next'
import { Input } from '@/components/ui/input'
import { Checkbox } from '@/components/ui/checkbox'
import { Label } from '@/components/ui/label'
import { toast } from '@/lib/toast'
import { adminAuthApi } from '@/api/auth'
import { isHandledApiError } from '@/api/request'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

const loginForm = ref({
  username: '',
  password: '',
  remember: false
})
const loginLoading = ref(false)
const showPassword = ref(false)
const loginHelp = ref<'help' | 'password' | 'language' | null>(null)
const helpDialog = ref<HTMLDialogElement | null>(null)
watch(loginHelp, value => {
  if (value) helpDialog.value?.showModal()
  else helpDialog.value?.close()
}, { flush: 'post' })
const loginHelpTitle = computed(() => loginHelp.value === 'password' ? '找回密码' : loginHelp.value === 'language' ? '语言设置' : '帮助中心')
const passwordInput = ref<{ $el?: HTMLElement } | null>(null)

const focusPassword = async () => {
  await nextTick()
  const element = passwordInput.value?.$el
  if (element instanceof HTMLInputElement) element.focus()
}

const features = [
  { title: '实习支教风采', desc: '展示实习支教故事', icon: ImageIcon },
  { title: '成长记录', desc: '见证成长足迹', icon: Library },
  { title: '实践成果', desc: '分享实践成果', icon: PlaySquare },
  { title: '传递温暖', desc: '传播教育力量', icon: Star }
]

const handleLogin = async () => {
  if (loginLoading.value) {
    return
  }

  const username = loginForm.value.username.trim()
  const password = loginForm.value.password

  if (!username) {
    toast.warning('请输入用户名')
    return
  }
  if (!password) {
    toast.warning('请输入密码')
    return
  }

  loginLoading.value = true
  try {
    const result = await adminAuthApi.login({ username, password })
    const target = loginForm.value.remember ? localStorage : sessionStorage
    clearSession()
    target.setItem('access_token', result.token)
    target.setItem('token_type', result.token_type)
    target.setItem('expires_in', String(result.expires_in))
    userStore.setIdentity(result.user)

    toast.success('登录成功')
    router.push(String(userStore.defaultEntryRoute))
  } catch (error) {
    if (error instanceof Error && !isHandledApiError(error) && error.name !== 'AxiosError') {
      toast.error(error.message || '登录失败')
    }
  } finally {
    loginLoading.value = false
  }
}
</script>

<style scoped lang="scss">
.login-page {
  position: relative;
  width: 100vw;
  min-width: 0;
  height: 100vh;
  min-height: 620px;
  overflow: hidden auto;
  color: #142039;
  background: #dff1f8;
}

.scene-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  background-image: url("@/assets/login-children-bg.jpg");
  background-position: center 50%;
  background-size: cover;
  filter: saturate(1.1) contrast(1.03);
  transform: none;
}

.sky-wash {
  position: absolute;
  inset: 0;
  z-index: 1;
  background:
    radial-gradient(circle at 13% 43%, rgba(255, 252, 216, 0.66) 0 16%, rgba(255, 255, 255, 0.22) 31%, transparent 52%),
    linear-gradient(90deg, rgba(255, 255, 255, 0.44) 0 31%, rgba(255, 255, 255, 0.12) 54%, rgba(255, 255, 255, 0.02) 82%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.06) 0 48%, rgba(85, 157, 35, 0.13) 100%);

  &::after {
    content: "";
    position: absolute;
    right: 0;
    bottom: 84px;
    left: 0;
    height: 216px;
    background: linear-gradient(180deg, rgba(71, 145, 28, 0.04), rgba(77, 153, 31, 0.34));
  }
}

.login-header {
  position: absolute;
  top: 0;
  right: 0;
  left: 0;
  z-index: 7;
  height: 114px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 52px 78px 0;
}

.brand-block {
  display: flex;
  align-items: center;
  gap: 18px;

  img {
    width: 82px;
    height: 76px;
    object-fit: contain;
    filter: drop-shadow(0 6px 10px rgba(15, 23, 42, 0.12));
  }

  h1 {
    margin: 0;
    color: #192142;
    font-size: 33px;
    font-weight: 900;
    letter-spacing: 0;
  }

  p {
    margin: 10px 0 0;
    color: #52744c;
    font-size: 17px;
    letter-spacing: 0;
  }
}

.top-links {
  display: flex;
  align-items: center;
  gap: 14px;
  color: #28354d;
  font-size: 16px;

  .top-link {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: inherit;
    cursor: pointer;
  }

  .top-link:hover { color: #18ad50; }

  .top-link:focus-visible { outline: 2px solid #18ad50; outline-offset: 3px; }

  i {
    width: 1px;
    height: 18px;
    background: rgba(40, 53, 77, 0.25);
  }

  span {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }

  .help-dot {
    width: 20px;
    height: 20px;
    justify-content: center;
    border: 1px solid currentColor;
    border-radius: 50%;
    font-size: 14px;
    font-weight: 800;
  }
}

.login-main {
  position: absolute;
  top: calc(50% + 11px);
  transform: translateY(-50%);
  right: 0;
  left: 0;
  z-index: 6;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 560px;
  align-items: center;
  gap: 96px;
  padding: 0 118px 0 130px;
}

.hero-copy {
  position: relative;
  min-height: 500px;
}

.hero-copy h2 {
  margin: 0;
  color: #233125;
  font-family: "STXingkai", "华文行楷", "STKaiti", "KaiTi", "FangSong", serif;
  font-size: 74px;
  font-weight: 900;
  line-height: 1.12;
  letter-spacing: 4px;
  text-shadow: 0 3px 8px rgba(255, 255, 255, 0.18);

  span {
    display: block;

    &:first-child {
      color: #5ba23a;
    }
  }
}

.brush {
  position: relative;
  width: 452px;
  margin-top: -4px;
  margin-left: 55px;
  padding: 9px 22px 12px;
  color: #fff;
  background: #315b7a;
  border-radius: 8px;
  font-size: 29px;
  font-weight: 800;
  letter-spacing: 2px;
}

.hero-copy p {
  width: 545px;
  margin: 34px 0 0 7px;
  color: #3a423b;
  font-size: 22px;
  font-weight: 500;
  line-height: 1.48;
  text-shadow: 0 2px 12px rgba(255, 255, 255, 0.8);
}

.heart-mark {
  position: absolute;
  z-index: 2;
  left: 610px;
  top: 316px;
  color: #5fa43d;
  font-family: "Comic Sans MS", cursive;
  font-size: 58px;
  font-weight: 700;
  transform: rotate(-12deg);
}

.paper-plane {
  position: absolute;
  left: 590px;
  top: 34px;
  width: 100px;
  height: 88px;

  &::before {
    content: "";
    position: absolute;
    left: -42px;
    top: 48px;
    width: 90px;
    height: 40px;
    border-top: 3px dashed #63a948;
    border-radius: 50%;
    transform: rotate(18deg);
  }

  span {
    position: absolute;
    right: 0;
    top: 0;
    width: 54px;
    height: 42px;
    border: 4px solid #70ad46;
    clip-path: polygon(0 35%, 100% 0, 64% 100%, 44% 55%);
    transform: rotate(-24deg);
  }
}

.login-card {
  position: relative;
  z-index: 9;
  width: 560px;
  padding: 52px 42px 110px;
  overflow: hidden;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.965);
  box-shadow: 0 24px 68px rgba(25, 77, 116, 0.16);
  text-align: center;
}

.card-logo {
  display: block;
  width: 88px;
  height: 78px;
  object-fit: contain;
  margin: 0 auto 18px;
}

.login-card h3 {
  margin: 0;
  color: #17233d;
  font-size: 39px;
  font-weight: 900;
  letter-spacing: 0;
}

.card-subtitle {
  margin: 8px 0 8px;
  color: #26364e;
  font-size: 20px;
}

.title-line {
  display: block;
  width: 42px;
  height: 3px;
  margin: 0 auto 24px;
  border-radius: 999px;
  background: #315b7a;
}

.feature-strip {
  position: absolute;
  z-index: 4;
  left: 128px;
  bottom: 150px;
  display: grid;
  grid-template-columns: repeat(4, 156px);
  gap: 10px;
}

.feature-item {
  min-height: 116px;
  display: grid;
  justify-items: center;
  align-content: start;
  gap: 8px;
  padding: 0 14px;
  border-right: 1px solid rgba(255, 255, 255, 0.65);
  color: #fff;
  text-shadow: 0 2px 10px rgba(30, 73, 32, 0.48);

  strong {
    max-width: 100%;
    font-size: 16px;
    line-height: 1.15;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  span {
    max-width: 100%;
    font-size: 13px;
    line-height: 1.25;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.leaf {
  position: absolute;
  z-index: 2;
  width: 34px;
  height: 15px;
  border-radius: 100% 0 100% 0;
  background: linear-gradient(90deg, rgba(154, 203, 69, 0.25), rgba(96, 174, 45, 0.9));
  filter: blur(1px);
}

.leaf-a {
  left: 42px;
  top: 358px;
  transform: rotate(-18deg);
}

.leaf-b {
  left: 855px;
  top: 165px;
  transform: rotate(-18deg);
}

.leaf-c {
  left: 943px;
  top: 205px;
  transform: rotate(22deg);
}

.bottom-wave {
  position: absolute;
  z-index: 2;
  right: 0;
  bottom: 92px;
  left: 0;
  height: 104px;
  background: linear-gradient(180deg, rgba(229, 247, 202, 0.22), rgba(210, 238, 166, 0.74));
  clip-path: polygon(0 44%, 36% 76%, 68% 34%, 100% 58%, 100% 100%, 0 100%);
}

.people-line {
  position: absolute;
  left: 500px;
  bottom: 12px;
  color: rgba(104, 161, 48, 0.38);
  font-size: 42px;
  letter-spacing: 10px;
}

.login-footer {
  position: absolute;
  z-index: 5;
  right: 0;
  bottom: 0;
  left: 0;
  height: 92px;
  display: grid;
  grid-template-columns: 90px 1fr 1fr;
  align-items: center;
  gap: 24px;
  padding: 0 96px;
  background: rgba(255, 255, 255, 0.88);
  color: #5d6673;
  font-size: 15px;

  p {
    margin: 5px 0;
  }
}

.footer-heart {
  color: #5f9f45;
  font-family: "Comic Sans MS", cursive;
  font-size: 58px;
  line-height: 1;
}

.login-help-backdrop {
  position: fixed;
  inset: 0;
  margin: 0;
  border: 0;
  width: 100%;
  height: 100%;
  max-width: none;
  max-height: none;
  &[open] { display: grid; }
  &::backdrop { background: transparent; }
  place-items: center;
  padding: 24px;
  background: rgba(15, 23, 42, 0.48);
}

.login-help-panel {
  position: relative;
  width: min(100%, 430px);
  padding: 30px;
  border-radius: 16px;
  background: white;
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.22);

  h2 { margin: 0 0 14px; font-size: 23px; }
  p { margin: 0 0 22px; color: #475569; line-height: 1.8; }
}

.login-help-close {
  position: absolute;
  top: 12px;
  right: 16px;
  font-size: 26px;
  color: #64748b;
}

.login-help-confirm {
  border-radius: 8px;
  padding: 10px 20px;
  background: #18ad50;
  color: white;
  font-weight: 600;
}

@media (min-width: 1181px) and (max-width: 1490px) {
  .login-main { grid-template-columns: minmax(0,1fr) 520px; gap: 32px; padding: 0 6%; }
  .login-card { width: 100%; }
  .paper-plane, .heart-mark { display: none; }
  .feature-strip { left: 6%; grid-template-columns: repeat(4, 135px); }
}
@media (min-width: 1181px) and (max-height: 870px) {
  .login-page { min-height: 720px; }
  .login-header { padding: 20px 6% 0; }
  .login-main { top: 51%; }
  .login-card { padding: 24px 38px 80px; }
  .card-logo { height: 46px; margin-bottom: 6px; }
  .login-card h3 { font-size: 30px; }
  .hero-copy { min-height: 430px; }
  .hero-copy h2 { font-size: 58px; }
  .feature-strip { bottom: 80px; }
  .login-footer { height: 64px; }
}
@media (max-width: 1180px) {
  .login-page { min-height: 0; height: 100dvh; display: flex; flex-direction: column; }
  .scene-bg { transform: none; }
  .login-header, .login-main, .login-footer { position: relative; inset: auto; transform: none; flex-shrink: 0; }
  .login-header { height: auto; padding: 18px 5%; align-items: center; }
  .brand-block { gap: 8px; img { width: 44px; height: 44px; } h1 { font-size: 21px; } p { display: none; } }
  .login-main { flex-grow: 1; display: grid; grid-template-columns: minmax(0,1fr); padding: 20px 16px; }
  .hero-copy, .feature-strip, .footer-heart, .leaf, .heart-mark, .bottom-wave { display: none; }
  .login-card { width: min(100%, 520px); margin: 0 auto; padding: 28px 32px 86px; }
  .card-logo { height: 54px; margin-bottom: 10px; }
  .login-card h3 { font-size: 30px; }
  .card-subtitle { font-size: 17px; }
  .login-footer { height: auto; display: block; padding: 10px; font-size: 13px; text-align: center; }
}
@media (max-width: 560px) {
  .login-header { padding: 15px 16px; }
  .brand-block h1 { font-size: 17px; }
  .brand-block img { width: 32px; height: 32px; }
  .top-links { font-size: 13px; i, .top-link:last-child { display: none; } }
  .login-card { padding: 24px 18px 82px; }
  .login-options { font-size: 13px; flex-wrap: wrap; gap: 8px; }
  .login-options :deep(label) { font-size: 13px; }
}
</style>
