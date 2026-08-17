<template>
  <div class="login-container">
    <div class="login-card">
      <h2 class="login-title">云盘系统</h2>
      <el-tabs v-model="activeTab" stretch>
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginForm" :model="loginData" :rules="loginRules" label-width="0">
            <el-form-item prop="username">
              <el-input v-model="loginData.username" placeholder="用户名" prefix-icon="el-icon-user" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="loginData.password" type="password" placeholder="密码"
                        prefix-icon="el-icon-lock" @keyup.enter.native="handleLogin" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" style="width:100%" @click="handleLogin">
                登录
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="注册" name="register">
          <el-form ref="registerForm" :model="registerData" :rules="registerRules" label-width="0">
            <el-form-item prop="username">
              <el-input v-model="registerData.username" placeholder="用户名" prefix-icon="el-icon-user" />
            </el-form-item>
            <el-form-item prop="nickname">
              <el-input v-model="registerData.nickname" placeholder="昵称（选填）" prefix-icon="el-icon-postcard" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="registerData.password" type="password" placeholder="密码（至少4位）"
                        prefix-icon="el-icon-lock" show-password />
            </el-form-item>
            <el-form-item prop="confirmPassword">
              <el-input v-model="registerData.confirmPassword" type="password" placeholder="确认密码"
                        prefix-icon="el-icon-lock" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="success" :loading="loading" style="width:100%" @click="handleRegister">
                注册
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script>
import { userApi } from '../api';

export default {
  name: 'Login',
  data() {
    const validateConfirmPassword = (rule, value, callback) => {
      if (value !== this.registerData.password) {
        callback(new Error('两次密码输入不一致'));
      } else {
        callback();
      }
    };
    return {
      activeTab: 'login',
      loading: false,
      loginData: { username: '', password: '' },
      registerData: { username: '', nickname: '', password: '', confirmPassword: '' },
      loginRules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
      },
      registerRules: {
        username: [
          { required: true, message: '请输入用户名', trigger: 'blur' },
          { min: 3, max: 20, message: '用户名长度应为3-20个字符', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入密码', trigger: 'blur' },
          { min: 4, message: '密码至少需要4个字符', trigger: 'blur' }
        ],
        confirmPassword: [
          { required: true, message: '请确认密码', trigger: 'blur' },
          { validator: validateConfirmPassword, trigger: 'blur' }
        ]
      }
    };
  },
  methods: {
    handleLogin() {
      this.$refs.loginForm.validate(async (valid) => {
        if (!valid) return;
        this.loading = true;
        try {
          const res = await userApi.login(this.loginData);
          this.$store.dispatch('login', res.data);
          this.$message.success('登录成功');
          this.$router.push('/disk');
        } catch (e) {
          // Error already handled by interceptor
        } finally {
          this.loading = false;
        }
      });
    },
    handleRegister() {
      this.$refs.registerForm.validate(async (valid) => {
        if (!valid) return;
        this.loading = true;
        try {
          await userApi.register({
            username: this.registerData.username,
            password: this.registerData.password,
            nickname: this.registerData.nickname
          });
          this.$message.success('注册成功，请登录');
          this.activeTab = 'login';
          this.loginData.username = this.registerData.username;
          this.registerData = { username: '', nickname: '', password: '', confirmPassword: '' };
        } catch (e) {
          // Error already handled by interceptor
        } finally {
          this.loading = false;
        }
      });
    }
  }
};
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
  width: 420px;
  padding: 40px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
}
.login-title {
  text-align: center;
  color: #333;
  margin-bottom: 30px;
  font-size: 24px;
}
</style>
