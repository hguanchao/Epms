<template>
  <div class="login-page">
    <div class="grid-bg"></div>
    <div class="login-panel">
      <div class="brand-side">
        <div class="brand display"><span class="dot"></span>EPMS</div>
        <h1 class="display slogan">
          <span class="ghost">试用期</span><br />
          管理<br />
          <span class="accent">驾驶舱</span>
        </h1>
        <p class="tip">任职推送 · 方案匹配 · 目标确认 · 指标汇算 · 转正发起</p>
      </div>
      <el-form class="form" @submit.prevent="submit">
        <div class="eyebrow">SIGN IN / 登录</div>
        <el-form-item>
          <el-input v-model="account" placeholder="账号" size="large" @keyup.enter="submit" />
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="password"
            type="password"
            placeholder="密码"
            size="large"
            show-password
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-form-item>
          <div class="captcha-row">
            <el-input
              v-model="captchaCode"
              placeholder="图形验证码"
              size="large"
              @keyup.enter="submit"
            />
            <el-tooltip content="点击刷新，3 分钟有效" placement="top">
              <img
                v-if="captchaImg"
                :src="captchaImg"
                class="captcha-img"
                alt="图形验证码"
                @click="loadCaptcha"
              />
              <el-button v-else size="large" :loading="captchaLoading" @click="loadCaptcha">
                获取
              </el-button>
            </el-tooltip>
          </div>
        </el-form-item>
        <el-button class="submit" type="primary" size="large" :loading="loading" native-type="submit">
          进入驾驶舱
        </el-button>
        <p class="hint">所有登录方式均需图形验证码，验证码经 Captcha-Code 请求头提交</p>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useSessionStore } from '@/stores/session'
import { fetchGraphicsCaptcha } from '@/api/auth'

const router = useRouter()
const route = useRoute()
const session = useSessionStore()
const account = ref('')
const password = ref('')
const captchaCode = ref('')
const captchaImg = ref('')
const captchaLoading = ref(false)
const loading = ref(false)

async function loadCaptcha() {
  captchaLoading.value = true
  try {
    captchaImg.value = await fetchGraphicsCaptcha()
  } catch {
    captchaImg.value = ''
  } finally {
    captchaLoading.value = false
  }
}

// 进页面即取码：验证码是登录必填项，不该等用户点开才加载
loadCaptcha()

async function submit() {
  if (!account.value || !password.value) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  if (!captchaCode.value) {
    ElMessage.warning('请输入图形验证码')
    return
  }
  loading.value = true
  try {
    await session.login(account.value, password.value, captchaCode.value)
    ElMessage.success('欢迎回来')
    // 员工端被守卫拦截时会带 redirect，普通登录默认进驾驶舱
    router.push(String(route.query.redirect || '/'))
  } catch {
    // 验证码校验通过即作废：失败后必须刷新重取
    captchaCode.value = ''
    loadCaptcha()
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: clamp(20px, 4vw, 64px);
}

.grid-bg {
  position: fixed;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(rgba(255, 255, 255, 0.025) 1px, transparent 1px) 0 0 / 100% 72px,
    linear-gradient(90deg, rgba(255, 255, 255, 0.025) 1px, transparent 1px) 0 0 / 72px 100%;
}

.login-panel {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: clamp(32px, 6vw, 96px);
  width: min(1040px, 100%);
  border: 1px solid var(--line);
  border-radius: 20px;
  padding: clamp(32px, 6vw, 72px);
  background: rgba(16, 16, 23, 0.7);
  backdrop-filter: blur(12px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 18px;
}

.brand .dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--acid);
  box-shadow: 0 0 18px var(--acid);
}

.slogan {
  font-size: clamp(52px, 8vw, 104px);
  margin-top: 28px;
}

.tip {
  margin-top: 26px;
  color: var(--muted);
  font-size: 12px;
  letter-spacing: 0.24em;
}

.form :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.04);
}

.form .eyebrow {
  margin-bottom: 26px;
}

.captcha-row {
  display: flex;
  gap: 12px;
  width: 100%;
}

.captcha-img {
  height: 40px;
  border-radius: 6px;
  cursor: pointer;
  border: 1px solid var(--line);
}

.submit {
  width: 100%;
  margin-top: 8px;
  letter-spacing: 0.3em;
}

.hint {
  margin-top: 18px;
  font-size: 11px;
  color: var(--muted);
  letter-spacing: 0.1em;
}

@media (max-width: 760px) {
  .login-panel {
    grid-template-columns: 1fr;
  }
}
</style>
