import axios from 'axios';
import { Message } from 'element-ui';

const request = axios.create({
  baseURL: '/cloud-disk/api',
  timeout: 30000
});

request.interceptors.response.use(
  response => {
    const res = response.data;
    if (res.code !== 200) {
      Message.error(res.msg || '请求失败');
      return Promise.reject(new Error(res.msg || '请求失败'));
    }
    return res;
  },
  error => {
    Message.error('网络异常，请稍后重试');
    return Promise.reject(error);
  }
);

// User APIs
export const userApi = {
  login: (data) => request.post('/user/login', data),
  register: (data) => request.post('/user/register', data),
  getUserInfo: (userId) => request.get('/user/info', { params: { userId } }),
  // Admin
  getUnapprovedUsers: (page = 1, pageSize = 10) => request.get('/user/unapproved', {
    params: { page, pageSize }
  }),
  getApprovedUsers: (page = 1, pageSize = 10) => request.get('/user/approved', {
    params: { page, pageSize }
  }),
  approveUser: (adminUserId, userId) => request.post('/user/approve', null, {
    params: { adminUserId, userId }
  }),
  setUserRole: (adminUserId, userId, role) => request.post('/user/setRole', null, {
    params: { adminUserId, userId, role }
  }),
  resetPassword: (adminUserId, userId, newPassword) => request.post('/user/resetPassword', null, {
    params: { adminUserId, userId, newPassword }
  }),
  deleteUser: (adminUserId, userId) => request.post('/user/delete', null, {
    params: { adminUserId, userId }
  })
};

// File APIs
export const fileApi = {
  // Personal disk
  getFileList: (userId, parentId) => request.get('/file/list', { params: { userId, parentId } }),
  uploadFile: (file, userId, parentId, relativePath) => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('userId', userId);
    if (parentId) formData.append('parentId', parentId);
    if (relativePath) formData.append('relativePath', relativePath);
    return request.post('/file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },
  createFolder: (folderName, userId, parentId) => request.post('/file/mkdir', null, {
    params: { folderName, userId, parentId }
  }),
  deleteFile: (fileId, userId) => request.post('/file/delete', null, {
    params: { fileId, userId }
  }),
  renameFile: (fileId, userId, newName) => request.post('/file/rename', null, {
    params: { fileId, userId, newName }
  }),
  shareFile: (fileId, userId) => request.post('/file/share', null, {
    params: { fileId, userId }
  }),
  unshareFile: (fileId, userId) => request.post('/file/unshare', null, {
    params: { fileId, userId }
  }),
  // Public disk
  getPublicFileList: (parentId) => request.get('/file/public', { params: { parentId } }),
  // Space info
  getSpaceInfo: (userId) => request.get('/file/space', { params: { userId } }),
  // Download
  getDownloadUrl: (fileId) => '/cloud-disk/api/file/download?fileId=' + fileId,
  // Move
  moveFile: (fileId, userId, targetParentId) => {
    const params = { fileId, userId };
    if (targetParentId != null) params.targetParentId = targetParentId;
    return request.post('/file/move', null, { params });
  },
  // Folder tree
  getFolderTree: (userId, excludeFileId) => {
    const params = { userId };
    if (excludeFileId != null) params.excludeFileId = excludeFileId;
    return request.get('/file/folderTree', { params });
  }
};

// Share APIs
export const shareApi = {
  createShareLink: (fileId, userId) => request.post('/share/create', null, {
    params: { fileId, userId }
  }),
  verifyShareCode: (code) => request.get('/share/verify', { params: { code } }),
  getShareDownloadUrl: (code) => '/cloud-disk/api/share/download?code=' + code
};

export default request;
