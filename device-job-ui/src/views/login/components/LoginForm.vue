<template>
  <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" size="large">
    <el-form-item prop="username">
      <el-input v-model="loginForm.username" placeholder="用户名：admin">
        <template #prefix>
          <el-icon class="el-input__icon">
            <user />
          </el-icon>
        </template>
      </el-input>
    </el-form-item>
    <el-form-item prop="password">
      <el-input
        v-model="loginForm.password"
        type="password"
        placeholder="密码：admin123"
        show-password
        autocomplete="new-password"
      >
        <template #prefix>
          <el-icon class="el-input__icon">
            <lock />
          </el-icon>
        </template>
      </el-input>
    </el-form-item>
    <el-form-item v-if="captchaEnabled" prop="validateCode">
      <el-input v-model="loginForm.validateCode" placeholder="验证码" maxlength="4" style="width: 60%">
        <template #prefix>
          <el-icon class="el-input__icon"><picture /></el-icon>
        </template>
      </el-input>
      <img :src="captchaUrl" class="captcha-img" @click="refreshCaptcha" title="点击刷新" />
    </el-form-item>
  </el-form>
  <div class="login-btn">
    <el-button :icon="CircleClose" round size="large" @click="resetForm(loginFormRef)"> 重置 </el-button>
    <el-button :icon="UserFilled" round size="large" type="primary" :loading="loading" @click="login(loginFormRef)">
      登录
    </el-button>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount } from "vue";
import { useRouter } from "vue-router";
import { HOME_URL } from "@/config";
import { Login } from "@/api/interface";
import { ElNotification } from "element-plus";
import { loginApi } from "@/api/modules/login";
import { useUserStore } from "@/stores/modules/user";
import { useTabsStore } from "@/stores/modules/tabs";
import { useKeepAliveStore } from "@/stores/modules/keepAlive";
import { initDynamicRouter } from "@/routers/modules/dynamicRouter";
import { CircleClose, UserFilled } from "@element-plus/icons-vue";
import type { ElForm } from "element-plus";

const router = useRouter();
const userStore = useUserStore();
const tabsStore = useTabsStore();
const keepAliveStore = useKeepAliveStore();

type FormInstance = InstanceType<typeof ElForm>;
const loginFormRef = ref<FormInstance>();
const loginRules = reactive({
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }]
});

const loading = ref(false);
const captchaEnabled = ref(false);
const captchaUrl = ref("");

const loginForm = reactive<Login.ReqLoginForm & { validateCode?: string }>({
  username: "admin",
  password: "admin123"
});

// 刷新验证码（通过 /api 代理到 RuoYi）
const refreshCaptcha = () => {
  captchaUrl.value = "/api/captcha/captchaImage?time=" + new Date().getTime();
};

// login
const login = (formEl: FormInstance | undefined) => {
  if (!formEl) return;
  formEl.validate(async valid => {
    if (!valid) return;
    loading.value = true;
    try {
      // 1.执行登录接口 (RuoYi: POST /login, form data, Shiro session)
      await loginApi({
        username: loginForm.username,
        password: loginForm.password,
        rememberMe: false,
        validateCode: loginForm.validateCode || ""
      });

      // 2.设置登录状态标记（RuoYi 用 Session Cookie，token 只做前端状态标记）
      userStore.setToken("logged_in");

      // 3.添加动态路由
      await initDynamicRouter();

      // 4.清空 tabs、keepAlive 数据
      tabsStore.setTabs([]);
      keepAliveStore.setKeepAliveName([]);

      // 5.跳转到首页
      router.push(HOME_URL);
      ElNotification({
        title: "登录成功",
        message: `欢迎回来，${loginForm.username}`,
        type: "success",
        duration: 3000
      });
    } finally {
      loading.value = false;
    }
  });
};

// resetForm
const resetForm = (formEl: FormInstance | undefined) => {
  if (!formEl) return;
  formEl.resetFields();
};

onMounted(() => {
  // 监听 enter 事件（调用登录）
  document.onkeydown = (e: KeyboardEvent) => {
    if (e.code === "Enter" || e.code === "enter" || e.code === "NumpadEnter") {
      if (loading.value) return;
      login(loginFormRef.value);
    }
  };
});

onBeforeUnmount(() => {
  document.onkeydown = null;
});
</script>

<style scoped lang="scss">
@import "../index.scss";
.captcha-img {
  height: 40px;
  margin-left: 8px;
  cursor: pointer;
}
</style>
