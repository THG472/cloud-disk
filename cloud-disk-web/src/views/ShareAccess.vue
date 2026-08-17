<template>
  <div class="share-access-container">
    <div class="share-card">
      <h1 class="share-title">
        <i class="el-icon-cloud"></i> 云盘文件分享
      </h1>
      <p class="share-desc">请输入提取码以下载分享的文件</p>

      <!-- Code Input -->
      <div class="code-section" v-if="!fileInfo">
        <el-input
          v-model="shareCode"
          placeholder="请输入6位提取码"
          maxlength="6"
          size="large"
          class="code-input"
          @keyup.enter.native="verifyCode"
          clearable>
          <template slot="prepend">提取码</template>
        </el-input>
        <el-button type="primary" size="large" :loading="verifying"
                   @click="verifyCode" style="margin-top:16px;width:100%;">
          验证提取码
        </el-button>
        <p v-if="errorMsg" style="color:#F56C6C;margin-top:12px;text-align:center;">
          {{ errorMsg }}
        </p>
      </div>

      <!-- File Info after verification -->
      <div class="file-section" v-else>
        <div class="file-info-card">
          <i class="el-icon-document" style="font-size:48px;color:#409EFF;"></i>
          <h3>{{ fileInfo.fileName }}</h3>
          <p class="file-meta">
            <span>{{ formatSize(fileInfo.fileSize) }}</span>
            <span v-if="fileInfo.fileType"> · {{ fileInfo.fileType }}</span>
          </p>
        </div>
        <el-button type="primary" size="large" icon="el-icon-download"
                   @click="downloadFile" style="margin-top:20px;width:100%;">
          下载文件
        </el-button>
        <el-button size="small" @click="reset" style="margin-top:10px;width:100%;">
          重新输入提取码
        </el-button>
      </div>

      <p class="share-footer">分享来自云盘系统</p>
    </div>
  </div>
</template>

<script>
import { shareApi } from '../api';

export default {
  name: 'ShareAccess',
  data() {
    return {
      shareCode: '',
      fileInfo: null,
      errorMsg: '',
      verifying: false
    };
  },
  created() {
    // Auto-fill code from URL
    const code = this.$route.query.code;
    if (code) {
      this.shareCode = code;
    }
  },
  methods: {
    verifyCode() {
      const code = this.shareCode.trim().toUpperCase();
      if (!code) {
        this.errorMsg = '请输入提取码';
        return;
      }
      if (code.length !== 6) {
        this.errorMsg = '提取码为6位字符';
        return;
      }

      this.verifying = true;
      this.errorMsg = '';

      shareApi.verifyShareCode(code).then(res => {
        this.verifying = false;
        if (res.code === 200) {
          this.fileInfo = res.data;
        } else {
          this.errorMsg = res.msg || '提取码无效或分享已失效';
        }
      }).catch(() => {
        this.verifying = false;
        this.errorMsg = '验证失败，请稍后重试';
      });
    },
    downloadFile() {
      const url = shareApi.getShareDownloadUrl(this.fileInfo.shareCode);
      window.open(url, '_blank');
    },
    reset() {
      this.fileInfo = null;
      this.shareCode = '';
      this.errorMsg = '';
    },
    formatSize(size) {
      if (!size) return '未知';
      if (size < 1024) return size + ' B';
      if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB';
      if (size < 1024 * 1024 * 1024) return (size / (1024 * 1024)).toFixed(1) + ' MB';
      return (size / (1024 * 1024 * 1024)).toFixed(2) + ' GB';
    }
  }
};
</script>

<style scoped>
.share-access-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.share-card {
  background: #fff;
  border-radius: 12px;
  padding: 40px;
  width: 420px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
}

.share-title {
  text-align: center;
  font-size: 22px;
  color: #303133;
  margin-bottom: 8px;
}

.share-desc {
  text-align: center;
  color: #909399;
  font-size: 14px;
  margin-bottom: 28px;
}

.code-section {
  padding: 10px 0;
}

.file-section {
  text-align: center;
}

.file-info-card {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 28px 20px;
}

.file-info-card h3 {
  margin: 12px 0 6px;
  font-size: 16px;
  color: #303133;
  word-break: break-all;
}

.file-meta {
  color: #909399;
  font-size: 13px;
  margin: 0;
}

.share-footer {
  text-align: center;
  color: #c0c4cc;
  font-size: 12px;
  margin-top: 24px;
  margin-bottom: 0;
}
</style>
