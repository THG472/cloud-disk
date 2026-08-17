<template>
  <div class="user-management">
    <el-container>
      <el-header class="mgmt-header">
        <div class="header-left">
          <h2 @click="$router.push('/disk')" style="cursor:pointer;">☁ 云盘系统</h2>
        </div>
        <div class="header-right">
          <el-button size="small" @click="$router.push('/disk')">返回网盘</el-button>
        </div>
      </el-header>

      <el-main class="mgmt-main">
        <el-tabs v-model="activeTab" @tab-click="handleTabClick">
          <!-- Unapproved Users -->
          <el-tab-pane label="未审核用户" name="unapproved">
            <el-table :data="unapprovedUsers" style="width:100%" v-loading="loading1" border stripe
                      empty-text="暂无待审核用户">
              <el-table-column prop="id" label="ID" width="80" align="center" />
              <el-table-column prop="username" label="用户名" min-width="150" />
              <el-table-column prop="nickname" label="昵称" min-width="150" />
              <el-table-column prop="createTime" label="注册时间" width="180" align="center" />
              <el-table-column label="操作" width="120" align="center">
                <template slot-scope="scope">
                  <el-tooltip content="审核通过" placement="top">
                    <el-button type="text" icon="el-icon-check" class="action-btn action-approve"
                               @click="handleApprove(scope.row)"></el-button>
                  </el-tooltip>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              v-if="unapprovedTotal > 0"
              background layout="total, prev, pager, next"
              :total="unapprovedTotal"
              :page-size="pageSize1"
              :current-page.sync="currentPage1"
              @current-change="loadUnapprovedUsers"
              style="margin-top:15px;text-align:right;" />
          </el-tab-pane>

          <!-- Approved Users -->
          <el-tab-pane label="已审核用户" name="approved">
            <el-table :data="approvedUsers" style="width:100%" v-loading="loading2" border stripe
                      empty-text="暂无已审核用户">
              <el-table-column prop="id" label="ID" width="80" align="center" />
              <el-table-column prop="username" label="用户名" min-width="130" />
              <el-table-column prop="nickname" label="昵称" min-width="130" />
              <el-table-column label="角色" width="100" align="center">
                <template slot-scope="scope">
                  <el-tag :type="scope.row.role === 1 ? 'danger' : 'info'" size="small">
                    {{ scope.row.role === 1 ? '管理员' : '普通用户' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="usedSpace" label="已用空间" width="120" align="center">
                <template slot-scope="scope">{{ formatSize(scope.row.usedSpace) }}</template>
              </el-table-column>
              <el-table-column prop="createTime" label="注册时间" width="180" align="center" />
              <el-table-column label="操作" width="250" align="center">
                <template slot-scope="scope">
                  <el-tooltip :content="scope.row.role === 1 ? '取消管理员' : '设为管理员'" placement="top">
                    <el-button type="text"
                               :icon="scope.row.role === 1 ? 'el-icon-s-custom' : 'el-icon-s-custom'"
                               :class="['action-btn', scope.row.role === 1 ? 'action-grey' : 'action-star']"
                               @click="handleSetRole(scope.row)"></el-button>
                  </el-tooltip>
                  <el-tooltip content="重置密码" placement="top">
                    <el-button type="text" icon="el-icon-key" class="action-btn"
                               @click="openResetPasswordDialog(scope.row)"></el-button>
                  </el-tooltip>
                  <el-tooltip content="删除用户" placement="top">
                    <el-button type="text" icon="el-icon-delete" class="action-btn action-danger"
                               @click="handleDeleteUser(scope.row)"></el-button>
                  </el-tooltip>
                </template>
              </el-table-column>
            </el-table>
            <el-pagination
              v-if="approvedTotal > 0"
              background layout="total, prev, pager, next"
              :total="approvedTotal"
              :page-size="pageSize2"
              :current-page.sync="currentPage2"
              @current-change="loadApprovedUsers"
              style="margin-top:15px;text-align:right;" />
          </el-tab-pane>
        </el-tabs>
      </el-main>
    </el-container>

    <!-- Reset Password Dialog -->
    <el-dialog title="重置密码" :visible.sync="showResetDialog" width="400px">
      <el-form label-width="80px">
        <el-form-item label="用户名">
          <span>{{ resetTarget ? resetTarget.username : '' }}</span>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="newPassword" type="password" placeholder="至少4位" show-password
                    @keyup.enter.native="confirmResetPassword" />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="showResetDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmResetPassword">确定重置</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { userApi } from '../api';

export default {
  name: 'UserManagement',
  data() {
    return {
      activeTab: 'unapproved',
      unapprovedUsers: [],
      approvedUsers: [],
      loading1: false,
      loading2: false,
      showResetDialog: false,
      resetTarget: null,
      newPassword: '',
      currentPage1: 1,
      pageSize1: 10,
      unapprovedTotal: 0,
      currentPage2: 1,
      pageSize2: 10,
      approvedTotal: 0
    };
  },
  computed: {
    userId() {
      return this.$store.getters.user ? this.$store.getters.user.id : null;
    },
    isAdmin() {
      return this.$store.getters.user && this.$store.getters.user.role === 1;
    }
  },
  created() {
    if (!this.userId) {
      this.$router.push('/login');
      return;
    }
    if (!this.isAdmin) {
      this.$message.error('无权访问，仅管理员可操作');
      this.$router.push('/disk');
      return;
    }
    this.loadUnapprovedUsers();
  },
  methods: {
    handleTabClick(tab) {
      if (tab.name === 'unapproved') {
        this.loadUnapprovedUsers();
      } else {
        this.loadApprovedUsers();
      }
    },
    async loadUnapprovedUsers(page) {
      if (page) this.currentPage1 = page;
      this.loading1 = true;
      try {
        const res = await userApi.getUnapprovedUsers(this.currentPage1, this.pageSize1);
        const data = res.data;
        this.unapprovedUsers = data.records || [];
        this.unapprovedTotal = data.total || 0;
      } catch (e) {
        this.unapprovedUsers = [];
        this.unapprovedTotal = 0;
      } finally {
        this.loading1 = false;
      }
    },
    async loadApprovedUsers(page) {
      if (page) this.currentPage2 = page;
      this.loading2 = true;
      try {
        const res = await userApi.getApprovedUsers(this.currentPage2, this.pageSize2);
        const data = res.data;
        this.approvedUsers = data.records || [];
        this.approvedTotal = data.total || 0;
      } catch (e) {
        this.approvedUsers = [];
        this.approvedTotal = 0;
      } finally {
        this.loading2 = false;
      }
    },
    async handleApprove(row) {
      this.$confirm(`确定审核通过用户"${row.username}"吗？`, '确认审核', {
        confirmButtonText: '通过',
        cancelButtonText: '取消',
        type: 'success'
      }).then(async () => {
        try {
          await userApi.approveUser(this.userId, row.id);
          this.$message.success('审核通过');
          this.loadUnapprovedUsers();
        } catch (e) { /* handled by interceptor */ }
      }).catch(() => {});
    },
    async handleSetRole(row) {
      const newRole = row.role === 1 ? 0 : 1;
      const roleLabel = newRole === 1 ? '管理员' : '普通用户';
      this.$confirm(`确定将"${row.username}"的角色设为"${roleLabel}"吗？`, '设置角色', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          await userApi.setUserRole(this.userId, row.id, newRole);
          this.$message.success('角色修改成功');
          this.loadApprovedUsers();
        } catch (e) { /* handled by interceptor */ }
      }).catch(() => {});
    },
    openResetPasswordDialog(row) {
      this.resetTarget = row;
      this.newPassword = '';
      this.showResetDialog = true;
    },
    async confirmResetPassword() {
      if (!this.newPassword || this.newPassword.length < 4) {
        this.$message.warning('密码至少需要4个字符');
        return;
      }
      try {
        await userApi.resetPassword(this.userId, this.resetTarget.id, this.newPassword);
        this.$message.success('密码重置成功');
        this.showResetDialog = false;
      } catch (e) { /* handled by interceptor */ }
    },
    async handleDeleteUser(row) {
      if (row.id === this.userId) {
        this.$message.warning('不能删除自己');
        return;
      }
      this.$confirm(`确定删除用户"${row.username}"吗？此操作不可恢复！`, '删除确认', {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          await userApi.deleteUser(this.userId, row.id);
          this.$message.success('删除成功');
          this.loadApprovedUsers();
        } catch (e) { /* handled by interceptor */ }
      }).catch(() => {});
    },
    formatSize(bytes) {
      if (!bytes) return '0 B';
      if (bytes < 1024) return bytes + ' B';
      if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
      if (bytes < 1024 * 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
      return (bytes / (1024 * 1024 * 1024)).toFixed(2) + ' GB';
    }
  }
};
</script>

<style scoped>
.user-management {
  height: 100vh;
  display: flex;
  flex-direction: column;
}
.mgmt-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 0 24px;
  height: 60px;
  flex-shrink: 0;
}
.mgmt-header h2 {
  margin: 0;
  font-size: 20px;
  color: #fff;
}
.mgmt-main {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #f0f2f5;
}
.action-btn {
  font-size: 16px;
  padding: 4px 6px;
  margin: 0 1px;
  color: #606266;
  border: none;
  background: transparent;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}
.action-btn:hover {
  color: #409EFF;
  background: rgba(64, 158, 255, 0.1);
}
.action-btn.action-approve {
  color: #67C23A;
  font-size: 18px;
}
.action-btn.action-approve:hover {
  color: #67C23A;
  background: rgba(103, 194, 58, 0.1);
}
.action-btn.action-star {
  color: #E6A23C;
}
.action-btn.action-star:hover {
  color: #E6A23C;
  background: rgba(230, 162, 60, 0.1);
}
.action-btn.action-grey {
  color: #909399;
}
.action-btn.action-grey:hover {
  color: #606266;
  background: rgba(144, 147, 153, 0.1);
}
.action-btn.action-danger {
  color: #F56C6C;
}
.action-btn.action-danger:hover {
  color: #F56C6C;
  background: rgba(245, 108, 108, 0.1);
}
</style>
