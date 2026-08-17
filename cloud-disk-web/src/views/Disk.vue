<template>
  <div class="disk-container">
    <!-- Header -->
    <el-header class="disk-header">
      <div class="header-left">
        <h2>☁ 云盘系统</h2>
      </div>
      <div class="header-center">
        <el-tooltip effect="light" placement="bottom">
          <div slot="content">
            <div>已使用：{{ formatSize(user.usedSpace || 0) }}</div>
            <div>总空间：{{ formatSize(user.spaceLimit || 0) }}</div>
          </div>
          <div class="space-info">
            <i class="el-icon-s-data" style="margin-right:8px;font-size:14px;"></i>
            <span style="margin-right:6px;font-size:12px;">{{ spaceFormat(spacePercent) }}</span>
            <el-progress :percentage="spacePercent" :color="spaceColor" :stroke-width="10"
                         class="space-progress" :show-text="false" />
          </div>
        </el-tooltip>
      </div>
      <div class="header-right">
        <span class="user-info">
          <i class="el-icon-user"></i> {{ user.nickname || user.username }}
        </span>
        <el-button v-if="user.role === 1" size="small" icon="el-icon-setting"
                   @click="$router.push('/user-management')">用户管理</el-button>
        <el-button type="danger" size="small" @click="handleLogout">退出登录</el-button>
      </div>
    </el-header>

    <!-- Main Content -->
    <el-main class="disk-main">
      <!-- Tabs -->
      <el-tabs v-model="currentTab" @tab-click="handleTabClick">
        <el-tab-pane label="个人网盘" name="personal">
          <!-- Breadcrumb -->
          <el-breadcrumb separator="/" class="breadcrumb">
            <el-breadcrumb-item @click.native="navigateBreadcrumb(null, 'personal')">
              <i class="el-icon-s-home"></i> 根目录
            </el-breadcrumb-item>
            <el-breadcrumb-item
              v-for="(item, index) in personalBreadcrumb"
              :key="item.id"
              @click.native="navigateBreadcrumb(index, 'personal')">
              {{ item.fileName }}
            </el-breadcrumb-item>
          </el-breadcrumb>

          <!-- Toolbar -->
          <div class="toolbar">
            <el-button type="primary" size="small" icon="el-icon-upload" @click="showUploadDialog = true">
              上传文件
            </el-button>
            <el-button type="primary" size="small" icon="el-icon-folder-add" @click="showUploadFolderDialog = true">
              上传文件夹
            </el-button>
            <el-button type="success" size="small" icon="el-icon-folder-add" @click="showCreateFolderDialog = true">
              新建文件夹
            </el-button>
            <el-button type="info" size="small" icon="el-icon-refresh" @click="loadPersonalFiles">
              刷新
            </el-button>
          </div>

          <!-- File Table -->
          <el-table :data="personalFiles" style="width:100%" v-loading="personalLoading" @row-dblclick="handleFileDoubleClick">
            <el-table-column label="名称" min-width="280">
              <template slot-scope="scope">
                <i :class="scope.row.isFolder ? 'el-icon-folder' : 'el-icon-document'" style="margin-right:8px;color:#409EFF" />
                <span v-if="scope.row.isFolder" class="folder-link" @click="navigateIntoFolder(scope.row)">
                  {{ scope.row.fileName }}
                </span>
                <span v-else>{{ scope.row.fileName }}</span>
                <el-tag v-if="scope.row.isShared" size="mini" type="warning" style="margin-left:8px">已分享</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="大小" width="120" align="center">
              <template slot-scope="scope">
                <span v-if="!scope.row.isFolder">{{ formatSize(scope.row.fileSize) }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="100" align="center">
              <template slot-scope="scope">
                <span v-if="!scope.row.isFolder">{{ scope.row.fileType || '未知' }}</span>
                <span v-else>文件夹</span>
              </template>
            </el-table-column>
            <el-table-column label="修改时间" width="180" align="center">
              <template slot-scope="scope">{{ scope.row.updateTime || scope.row.createTime }}</template>
            </el-table-column>
            <el-table-column label="操作" width="340" align="center">
              <template slot-scope="scope">
                <el-tooltip v-if="!scope.row.isFolder" content="下载" placement="top">
                  <el-button type="text" icon="el-icon-download" class="action-btn"
                             @click="handleDownload(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip v-if="isPreviewable(scope.row)" content="预览" placement="top">
                  <el-button type="text" icon="el-icon-view" class="action-btn action-preview"
                             @click="handlePreview(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip content="重命名" placement="top">
                  <el-button type="text" icon="el-icon-edit-outline" class="action-btn"
                             @click="openRenameDialog(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip content="移动到" placement="top">
                  <el-button type="text" icon="el-icon-sort" class="action-btn"
                             @click="openMoveDialog(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip v-if="!scope.row.isShared" content="分享至公共盘" placement="top">
                  <el-button type="text" icon="el-icon-share" class="action-btn action-share"
                             @click="handleShare(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip v-else content="取消分享" placement="top">
                  <el-button type="text" icon="el-icon-close" class="action-btn action-grey"
                             @click="handleUnshare(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip v-if="!scope.row.isFolder" content="外部分享" placement="top">
                  <el-button type="text" icon="el-icon-link" class="action-btn action-extshare"
                             @click="openExtShareDialog(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip content="删除" placement="top">
                  <el-button type="text" icon="el-icon-delete" class="action-btn action-danger"
                             @click="handleDelete(scope.row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- Public Disk Tab -->
        <el-tab-pane label="公共网盘" name="public">
          <el-breadcrumb separator="/" class="breadcrumb">
            <el-breadcrumb-item @click.native="navigateBreadcrumb(null, 'public')">
              <i class="el-icon-s-home"></i> 根目录
            </el-breadcrumb-item>
            <el-breadcrumb-item
              v-for="(item, index) in publicBreadcrumb"
              :key="item.id"
              @click.native="navigateBreadcrumb(index, 'public')">
              {{ item.fileName }}
            </el-breadcrumb-item>
          </el-breadcrumb>

          <div class="toolbar">
            <el-button type="info" size="small" icon="el-icon-refresh" @click="loadPublicFiles">
              刷新
            </el-button>
          </div>

          <el-table :data="publicFiles" style="width:100%" v-loading="publicLoading" @row-dblclick="handlePublicFileDoubleClick">
            <el-table-column label="名称" min-width="280">
              <template slot-scope="scope">
                <i :class="scope.row.isFolder ? 'el-icon-folder' : 'el-icon-document'" style="margin-right:8px;color:#67C23A" />
                <span v-if="scope.row.isFolder" class="folder-link" @click="navigateIntoPublicFolder(scope.row)">
                  {{ scope.row.fileName }}
                </span>
                <span v-else>{{ scope.row.fileName }}</span>
              </template>
            </el-table-column>
            <el-table-column label="大小" width="120" align="center">
              <template slot-scope="scope">
                <span v-if="!scope.row.isFolder">{{ formatSize(scope.row.fileSize) }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="100" align="center">
              <template slot-scope="scope">
                <span v-if="!scope.row.isFolder">{{ scope.row.fileType || '未知' }}</span>
                <span v-else>文件夹</span>
              </template>
            </el-table-column>
            <el-table-column label="分享者" width="120" align="center">
              <template slot-scope="scope">{{ scope.row.sharedByUsername || scope.row.sharedBy }}</template>
            </el-table-column>
            <el-table-column label="修改时间" width="180" align="center">
              <template slot-scope="scope">{{ scope.row.updateTime || scope.row.createTime }}</template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center">
              <template slot-scope="scope">
                <el-tooltip v-if="!scope.row.isFolder" content="下载" placement="top">
                  <el-button type="text" icon="el-icon-download" class="action-btn"
                             @click="handleDownload(scope.row)"></el-button>
                </el-tooltip>
                <el-tooltip v-if="isPreviewable(scope.row)" content="预览" placement="top">
                  <el-button type="text" icon="el-icon-view" class="action-btn action-preview"
                             @click="handlePreview(scope.row)"></el-button>
                </el-tooltip>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-main>

    <!-- Upload File Dialog -->
    <el-dialog title="上传文件" :visible.sync="showUploadDialog" width="450px">
      <el-upload
        ref="fileUpload"
        drag
        multiple
        :auto-upload="false"
        :on-change="handleFileChange"
        :file-list="uploadFileList"
        action="">
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
      </el-upload>
      <div style="margin-top:10px;color:#999;font-size:12px;">
        上传路径： {{ currentUploadPath || '根目录' }}
      </div>
      <span slot="footer">
        <el-button @click="showUploadDialog = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="uploadFiles">上传</el-button>
      </span>
    </el-dialog>

    <!-- Upload Folder Dialog -->
    <el-dialog title="上传文件夹" :visible.sync="showUploadFolderDialog" width="450px">
      <div style="text-align:center;padding:20px;">
        <input ref="folderInput" type="file" webkitdirectory multiple
               style="display:block;margin:0 auto"
               @change="handleFolderSelected" />
        <div style="margin-top:10px;color:#999;font-size:12px;">
          选择一个文件夹，上传其中的所有文件。<br />
          上传路径： {{ currentUploadPath || '根目录' }}
        </div>
      </div>
      <span slot="footer">
        <el-button @click="showUploadFolderDialog = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="uploadFolderFiles">
          上传 {{ folderFiles.length }} 个文件
        </el-button>
      </span>
    </el-dialog>

    <!-- Create Folder Dialog -->
    <el-dialog title="新建文件夹" :visible.sync="showCreateFolderDialog" width="400px">
      <el-input v-model="newFolderName" placeholder="请输入文件夹名称" @keyup.enter.native="createFolder" />
      <span slot="footer">
        <el-button @click="showCreateFolderDialog = false">取消</el-button>
        <el-button type="primary" @click="createFolder">创建</el-button>
      </span>
    </el-dialog>

    <!-- Rename Dialog -->
    <el-dialog title="重命名" :visible.sync="showRenameDialog" width="400px">
      <el-input v-model="renameValue" placeholder="请输入新名称" @keyup.enter.native="confirmRename" />
      <span slot="footer">
        <el-button @click="showRenameDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmRename">确定</el-button>
      </span>
    </el-dialog>

    <!-- Move Dialog -->
    <el-dialog title="移动到" :visible.sync="showMoveDialog" width="500px">
      <div style="margin-bottom:10px;color:#666;">
        将 <strong>{{ moveTarget ? moveTarget.fileName : '' }}</strong> 移动到：
      </div>
      <el-tree
        ref="moveTree"
        :data="folderTree"
        :props="{ children: 'children', label: 'label' }"
        node-key="id"
        highlight-current
        :expand-on-click-node="true"
        @node-click="handleTreeSelect"
        style="max-height:350px;overflow-y:auto;">
        <span slot-scope="{ node }">
          <i class="el-icon-folder" style="color:#E6A23C;margin-right:6px;"></i>
          {{ node.label }}
        </span>
      </el-tree>
      <div style="margin-top:8px;color:#999;font-size:12px;">
        当前路径：{{ moveTargetPath || '根目录' }} &rarr; 
        <span style="color:#409EFF;">目标：{{ moveTargetPath2 || '根目录' }}</span>
      </div>
      <span slot="footer">
        <el-button @click="showMoveDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmMove">移动到此处</el-button>
      </span>
    </el-dialog>

    <!-- External Share Dialog -->
    <el-dialog title="外部分享" :visible.sync="showExtShareDialog" width="520px" @close="closeExtShare">
      <div v-if="extShareLink" style="text-align:center;">
        <p style="margin-bottom:16px;font-size:15px;">
          <i class="el-icon-document" style="color:#409EFF;"></i>
          {{ extShareLink.fileName }}
          <span style="color:#999;">({{ formatSize(extShareLink.fileSize) }})</span>
        </p>
        <div class="share-box">
          <div class="share-item">
            <span class="share-label">分享链接：</span>
            <div class="share-value">
              <el-input :value="shareFullUrl" readonly size="small" style="width:360px;" />
              <el-button size="small" icon="el-icon-document-copy" type="primary"
                         @click="copyShareUrl">复制链接</el-button>
            </div>
          </div>
          <div class="share-item" style="margin-top:12px;">
            <span class="share-label">提取码：</span>
            <span class="share-code">{{ extShareLink.shareCode }}</span>
            <el-button size="small" icon="el-icon-document-copy" type="success"
                       @click="copyShareCode">复制提取码</el-button>
          </div>
        </div>
        <p style="margin-top:16px;color:#909399;font-size:12px;">
          将链接和提取码发送给对方即可下载文件
        </p>
      </div>
    </el-dialog>

    <!-- Preview Dialog -->
    <el-dialog :title="previewName" :visible.sync="showPreviewDialog" width="900px" top="5vh"
               @close="closePreview">
      <div v-if="previewMode === 'image'" style="text-align:center;">
        <img :src="previewUrl" style="max-width:100%;max-height:70vh;" />
      </div>
      <div v-else-if="previewMode === 'pdf' || previewMode === 'office'" style="text-align:center;">
        <iframe :src="previewUrl" width="100%" height="600px" frameborder="0" />
      </div>
      <div v-else style="text-align:center;padding:40px;color:#909399;">
        <i class="el-icon-document" style="font-size:48px;"></i>
        <p>此文件类型暂不支持在线预览，请下载后查看</p>
        <el-button type="primary" @click="handleDownload(previewRow)">下载文件</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { fileApi, shareApi } from '../api';

export default {
  name: 'Disk',
  data() {
    return {
      user: {},
      currentTab: 'personal',
      // Personal disk
      personalFiles: [],
      personalLoading: false,
      personalParentId: null,
      personalBreadcrumb: [],
      // Public disk
      publicFiles: [],
      publicLoading: false,
      publicParentId: null,
      publicBreadcrumb: [],
      // Upload
      showUploadDialog: false,
      showUploadFolderDialog: false,
      uploadFileList: [],
      folderFiles: [],
      uploading: false,
      // Create folder
      showCreateFolderDialog: false,
      newFolderName: '',
      // Rename
      showRenameDialog: false,
      renameTarget: null,
      renameValue: '',
      // Move
      showMoveDialog: false,
      moveTarget: null,
      moveTargetId: null,
      moveTargetPath2: '',
      folderTree: [],
      // Space info
      spacePercent: 0,
      spaceColor: '#5cdbd3',
      // Preview
      showPreviewDialog: false,
      previewName: '',
      previewUrl: '',
      previewMode: '',
      previewRow: null,
      // External share
      showExtShareDialog: false,
      extShareLink: null
    };
  },
  computed: {
    userId() {
      return this.user.id;
    },
    currentUploadPath() {
      if (this.currentTab === 'personal') {
        return this.personalBreadcrumb.map(b => b.fileName).join('/');
      }
      return '';
    },
    moveTargetPath() {
      if (!this.moveTarget) return '';
      // Find the parent path in breadcrumb
      return this.personalBreadcrumb.map(b => b.fileName).join('/');
    },
    shareFullUrl() {
      if (!this.extShareLink) return '';
      return window.location.origin + '/#/share-access?code=' + this.extShareLink.shareCode;
    }
  },
  created() {
    this.user = this.$store.getters.user;
    if (!this.user) {
      this.$router.push('/login');
      return;
    }
    this.loadSpaceInfo();
    this.loadPersonalFiles();
  },
  methods: {
    // Navigation
    navigateIntoFolder(folder) {
      this.personalBreadcrumb.push({
        id: folder.id,
        fileName: folder.fileName
      });
      this.personalParentId = folder.id;
      this.loadPersonalFiles();
    },
    navigateIntoPublicFolder(folder) {
      this.publicBreadcrumb.push({
        id: folder.id,
        fileName: folder.fileName
      });
      this.publicParentId = folder.id;
      this.loadPublicFiles();
    },
    navigateBreadcrumb(index, tab) {
      if (tab === 'personal') {
        if (index === null || index < 0) {
          this.personalParentId = null;
          this.personalBreadcrumb = [];
        } else {
          this.personalParentId = this.personalBreadcrumb[index].id;
          this.personalBreadcrumb = this.personalBreadcrumb.slice(0, index + 1);
        }
        this.loadPersonalFiles();
      } else {
        if (index === null || index < 0) {
          this.publicParentId = null;
          this.publicBreadcrumb = [];
        } else {
          this.publicParentId = this.publicBreadcrumb[index].id;
          this.publicBreadcrumb = this.publicBreadcrumb.slice(0, index + 1);
        }
        this.loadPublicFiles();
      }
    },
    handleFileDoubleClick(row) {
      if (row.isFolder) {
        this.navigateIntoFolder(row);
      }
    },
    handlePublicFileDoubleClick(row) {
      if (row.isFolder) {
        this.navigateIntoPublicFolder(row);
      }
    },

    // Load data
    async loadPersonalFiles() {
      this.personalLoading = true;
      try {
        const res = await fileApi.getFileList(this.userId, this.personalParentId);
        this.personalFiles = res.data || [];
      } catch (e) {
        this.personalFiles = [];
      } finally {
        this.personalLoading = false;
      }
    },
    async loadPublicFiles() {
      this.publicLoading = true;
      try {
        const res = await fileApi.getPublicFileList(this.publicParentId);
        this.publicFiles = res.data || [];
      } catch (e) {
        this.publicFiles = [];
      } finally {
        this.publicLoading = false;
      }
    },
    async loadSpaceInfo() {
      try {
        const res = await fileApi.getSpaceInfo(this.userId);
        const data = res.data;
        if (data) {
          this.user.spaceLimit = data.spaceLimit;
          this.user.usedSpace = data.usedSpace;
          this.spacePercent = data.spaceLimit > 0
            ? Math.round((data.usedSpace / data.spaceLimit) * 10000) / 100
            : 0;
          if (this.spacePercent > 80) {
            this.spaceColor = '#ff4d4f';
          } else if (this.spacePercent > 50) {
            this.spaceColor = '#ffc53d';
          } else {
            this.spaceColor = '#5cdbd3';
          }
        }
      } catch (e) {
        // Ignore
      }
    },

    // Upload
    handleFileChange(file, fileList) {
      this.uploadFileList = fileList;
    },
    async uploadFiles() {
      if (this.uploadFileList.length === 0) {
        this.$message.warning('请先选择文件');
        return;
      }
      this.uploading = true;
      let successCount = 0;
      let failCount = 0;
      for (const f of this.uploadFileList) {
        try {
          await fileApi.uploadFile(f.raw, this.userId, this.personalParentId);
          successCount++;
        } catch (e) {
          failCount++;
        }
      }
      this.uploading = false;
      this.showUploadDialog = false;
      this.$message.success(`上传完成：成功 ${successCount} 个，失败 ${failCount} 个`);
      this.loadPersonalFiles();
      this.loadSpaceInfo();
      this.$refs.fileUpload.clearFiles();
      this.uploadFileList = [];
    },
    handleFolderSelected(e) {
      this.folderFiles = Array.from(e.target.files);
      if (this.folderFiles.length === 0) {
        this.$message.warning('未选择文件');
      }
    },
    async uploadFolderFiles() {
      if (this.folderFiles.length === 0) {
        this.$message.warning('请先选择文件夹');
        return;
      }
      this.uploading = true;
      let successCount = 0;
      let failCount = 0;
      // Group files by their relative paths
      const fileMap = new Map();
      for (const f of this.folderFiles) {
        const relPath = f.webkitRelativePath || f.relativePath || '';
        const parts = relPath.split('/');
        // Get folder structure: first part is folder name, rest is inner path
        const rootFolderName = parts[0];
        const innerPath = parts.slice(1, -1).join('/');
        if (!fileMap.has(rootFolderName)) {
          fileMap.set(rootFolderName, []);
        }
        fileMap.get(rootFolderName).push({ file: f, innerPath });
      }

      // Process each top-level folder
      for (const [folderName, files] of fileMap) {
        try {
          // Create the root folder
          const folderRes = await fileApi.createFolder(folderName, this.userId, this.personalParentId);
          const folderId = folderRes.data ? folderRes.data.id : null;

          // Upload files in the folder (handle inner directories)
          for (const { file, innerPath } of files) {
            // If there are inner directories, create them
            if (innerPath) {
              const pathParts = innerPath.split('/');
              let currentParentId = folderId || this.personalParentId;
              // Create subdirectories
              for (const part of pathParts) {
                try {
                  const subRes = await fileApi.createFolder(part, this.userId, currentParentId);
                  currentParentId = subRes.data ? subRes.data.id : currentParentId;
                } catch (e) {
                  // Folder might already exist, just continue
                }
              }
              // Upload the file
              await fileApi.uploadFile(file, this.userId, currentParentId);
            } else {
              // File directly in root folder
              await fileApi.uploadFile(file, this.userId, folderId || this.personalParentId);
            }
          }
          successCount += files.length;
        } catch (e) {
          failCount += files.length;
        }
      }
      this.uploading = false;
      this.showUploadFolderDialog = false;
      this.$refs.folderInput.value = '';
      this.folderFiles = [];
      this.$message.success(`文件夹上传完成：成功 ${successCount} 个，失败 ${failCount} 个`);
      this.loadPersonalFiles();
      this.loadSpaceInfo();
    },

    // Folder operations
    async createFolder() {
      if (!this.newFolderName.trim()) {
        this.$message.warning('请输入文件夹名称');
        return;
      }
      try {
        await fileApi.createFolder(this.newFolderName.trim(), this.userId, this.personalParentId);
        this.$message.success('文件夹创建成功');
        this.showCreateFolderDialog = false;
        this.newFolderName = '';
        this.loadPersonalFiles();
      } catch (e) {
        // Error handled by interceptor
      }
    },

    // Rename
    openRenameDialog(row) {
      this.renameTarget = row;
      this.renameValue = row.fileName;
      this.showRenameDialog = true;
    },
    async confirmRename() {
      if (!this.renameValue.trim()) {
        this.$message.warning('名称不能为空');
        return;
      }
      try {
        await fileApi.renameFile(this.renameTarget.id, this.userId, this.renameValue.trim());
        this.$message.success('重命名成功');
        this.showRenameDialog = false;
        this.loadPersonalFiles();
      } catch (e) {
        // Error handled by interceptor
      }
    },

    // Move
    async openMoveDialog(row) {
      this.moveTarget = row;
      this.moveTargetId = 0;
      this.moveTargetPath2 = '根目录';
      this.showMoveDialog = true;
      await this.loadFolderTree(row);
      this.$nextTick(() => {
        if (this.$refs.moveTree) {
          this.$refs.moveTree.setCurrentKey(0);
        }
      });
    },
    async loadFolderTree(targetRow) {
      try {
        const res = await fileApi.getFolderTree(this.userId, targetRow.id);
        this.folderTree = [{
          id: 0,
          label: '根目录',
          children: res.data || []
        }];
      } catch (e) {
        this.folderTree = [{
          id: 0,
          label: '根目录',
          children: []
        }];
      }
    },
    handleTreeSelect(data) {
      if (data.id === 0) {
        this.moveTargetId = 0;
        this.moveTargetPath2 = '根目录';
      } else {
        this.moveTargetId = data.id;
        this.moveTargetPath2 = data.label;
      }
    },
    async confirmMove() {
      if (!this.moveTarget) return;
      try {
        const targetPid = this.moveTargetId === 0 ? null : this.moveTargetId;
        await fileApi.moveFile(this.moveTarget.id, this.userId, targetPid);
        this.$message.success('移动成功');
        this.showMoveDialog = false;
        this.loadPersonalFiles();
      } catch (e) {
        // Error handled by interceptor
      }
    },

    // Delete
    handleDelete(row) {
      this.$confirm(`确定要删除"${row.fileName}"吗？${row.isFolder ? '文件夹内所有内容都将被删除！' : ''}`, '确认删除', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      }).then(async () => {
        try {
          await fileApi.deleteFile(row.id, this.userId);
          this.$message.success('删除成功');
          this.loadPersonalFiles();
          this.loadSpaceInfo();
        } catch (e) {
          // Error handled by interceptor
        }
      }).catch(() => {});
    },

    // Share
    async handleShare(row) {
      this.$confirm(`确定将"${row.fileName}"分享到公共网盘吗？所有人都将可以看到。`, '确认分享', {
        type: 'info',
        confirmButtonText: '分享',
        cancelButtonText: '取消'
      }).then(async () => {
        try {
          await fileApi.shareFile(row.id, this.userId);
          this.$message.success('分享成功');
          this.loadPersonalFiles();
          this.loadPublicFiles();
        } catch (e) {
          // Error handled by interceptor
        }
      }).catch(() => {});
    },

    // Unshare
    async handleUnshare(row) {
      this.$confirm(`确定将"${row.fileName}"从公共网盘中移除吗？`, '确认取消分享', {
        type: 'warning',
        confirmButtonText: '取消分享',
        cancelButtonText: '取消'
      }).then(async () => {
        try {
          await fileApi.unshareFile(row.id, this.userId);
          this.$message.success('取消分享成功');
          this.loadPersonalFiles();
          this.loadPublicFiles();
        } catch (e) {
          // Error handled by interceptor
        }
      }).catch(() => {});
    },

    // Download
    handleDownload(row) {
      const url = fileApi.getDownloadUrl(row.id);
      window.open(url, '_blank');
    },

    // Preview
    isPreviewable(row) {
      if (row.isFolder) return false;
      const ext = (row.fileType || '').toLowerCase();
      const previewExts = ['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp', 'svg', 'ico',
                           'pdf', 'doc', 'docx', 'xls', 'xlsx'];
      return previewExts.includes(ext) && row.previewUrl;
    },
    handlePreview(row) {
      const ext = (row.fileType || '').toLowerCase();
      if (['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp', 'svg', 'ico'].includes(ext)) {
        this.previewMode = 'image';
      } else if (ext === 'pdf') {
        this.previewMode = 'pdf';
      } else if (['doc', 'docx', 'xls', 'xlsx'].includes(ext)) {
        this.previewMode = 'office';
      } else {
        this.previewMode = 'unsupported';
      }
      this.previewName = row.fileName;
      this.previewUrl = row.previewUrl;
      this.previewRow = row;
      this.showPreviewDialog = true;
    },
    closePreview() {
      this.previewMode = '';
      this.previewName = '';
      this.previewUrl = '';
      this.previewRow = null;
    },

    // External share
    openExtShareDialog(row) {
      this.extShareLink = null;
      shareApi.createShareLink(row.id, this.user.id).then(res => {
        if (res.code === 200) {
          this.extShareLink = res.data;
          this.showExtShareDialog = true;
        } else {
          this.$message.error(res.msg || '创建分享链接失败');
        }
      }).catch(() => {
        this.$message.error('网络错误');
      });
    },
    closeExtShare() {
      this.extShareLink = null;
    },
    copyShareUrl() {
      const url = this.shareFullUrl;
      navigator.clipboard.writeText(url).then(() => {
        this.$message.success('分享链接已复制到剪贴板');
      }).catch(() => {
        this.$message.error('复制失败，请手动复制');
      });
    },
    copyShareCode() {
      navigator.clipboard.writeText(this.extShareLink.shareCode).then(() => {
        this.$message.success('提取码已复制到剪贴板');
      }).catch(() => {
        this.$message.error('复制失败，请手动复制');
      });
    },

    // Tab switch
    handleTabClick(tab) {
      this.currentTab = tab.name;
      if (tab.name === 'personal') {
        this.loadPersonalFiles();
      } else {
        this.loadPublicFiles();
      }
    },

    // Logout
    handleLogout() {
      this.$store.dispatch('logout');
      this.$router.push('/login');
    },

    // Format
    formatSize(bytes) {
      if (!bytes) return '0 B';
      if (bytes < 1024) return bytes + ' B';
      if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
      if (bytes < 1024 * 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
      return (bytes / (1024 * 1024 * 1024)).toFixed(2) + ' GB';
    },
    spaceFormat(percentage) {
      return percentage.toFixed(1) + '%';
    }
  }
};
</script>

<style scoped>
.disk-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
}
.disk-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  padding: 0 24px;
  height: 60px;
  flex-shrink: 0;
}
.header-left h2 {
  margin: 0;
  font-size: 20px;
  color: #fff;
}
.header-center {
  flex: 1;
  display: flex;
  justify-content: center;
}
.space-info {
  display: flex;
  align-items: center;
  color: #fff;
  font-size: 13px;
}
.space-progress {
  width: 160px;
}
.space-progress >>> .el-progress-bar__outer {
  background-color: rgba(255, 255, 255, 0.2) !important;
}
.space-progress >>> .el-progress-bar__inner {
  border-radius: 10px;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.user-info {
  color: #fff;
  font-size: 14px;
}
.disk-main {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #f0f2f5;
}
.breadcrumb {
  margin-bottom: 16px;
  padding: 10px 16px;
  background: #fff;
  border-radius: 4px;
}
.breadcrumb >>> .el-breadcrumb__item {
  cursor: pointer;
}
.toolbar {
  margin-bottom: 16px;
  display: flex;
  gap: 8px;
}
.folder-link {
  color: #409EFF;
  cursor: pointer;
  text-decoration: none;
}
.folder-link:hover {
  text-decoration: underline;
}
/* Action buttons */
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
.action-btn.action-share {
  color: #E6A23C;
}
.action-btn.action-share:hover {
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
.action-btn.action-preview {
  color: #409EFF;
}
.action-btn.action-preview:hover {
  color: #409EFF;
  background: rgba(64, 158, 255, 0.1);
}
.action-btn.action-extshare {
  color: #67C23A;
}
.action-btn.action-extshare:hover {
  color: #67C23A;
  background: rgba(103, 194, 58, 0.1);
}
</style>
