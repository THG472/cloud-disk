# 云盘系统（Cloud Disk）

一个基于 Spring Boot + Vue 的企业级网盘系统，支持文件/文件夹管理、在线预览、外链分享、用户审核、容量管理等功能。

---

## 一、项目简介

本项目是一个前后端分离的网页云盘系统，为用户提供私有云存储服务。支持文件上传下载、目录管理、文件移动/重命名、Office 文档在线预览、公共盘共享、外链提取码分享，以及管理员用户审核等完整功能。

### 项目结构

```
cloud-disk/
├── cloud-disk-server/     # 后端服务（Spring Boot）
│   └── src/main/java/com/clouddisk/
│       ├── controller/    # 控制器层（文件/分享/用户）
│       ├── service/       # 业务逻辑层
│       ├── mapper/        # MyBatis Plus 数据访问层
│       ├── entity/        # 数据库实体
│       ├── dto/           # 数据传输对象
│       └── config/        # 配置类（CORS/异常处理/资源映射等）
├── cloud-disk-web/        # 前端项目（Vue 2）
│   └── src/
│       ├── views/         # 页面（登录/网盘/分享/用户管理）
│       ├── api/           # 接口封装
│       ├── router/        # 路由
│       └── store/         # Vuex 状态管理
└── cloud-disk.sql         # 数据库初始化脚本
```

---

## 二、技术架构

### 后端（cloud-disk-server）

| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 1.8 | 运行环境 |
| Spring Boot | 2.7.18 | 基础框架 |
| MyBatis Plus | 3.5.3.1 | ORM 框架 |
| MySQL | 8.0.33 | 数据库 |
| FastJSON | 1.2.83 | JSON 处理 |
| Hutool | 5.8.23 | 工具类库 |
| Spring Security Crypto | - | BCrypt 密码加密 |
| Apache POI | 5.2.5 | Office 文档预览（Word/Excel 转 HTML） |
| Lombok | - | 简化代码 |

### 前端（cloud-disk-web）

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 2.7.14 | 前端框架 |
| Vue Router | 3.6.5 | 路由管理 |
| Vuex | 3.6.2 | 状态管理 |
| Element UI | 2.15.14 | UI 组件库 |
| Axios | 1.4.0 | HTTP 请求 |

---

## 三、功能说明

### 1. 用户认证与权限

- **注册 / 登录**：用户名密码登录，密码采用 BCrypt 加密存储
- **账号审核机制**：新注册用户默认 `status=0`（未审核），需管理员审核通过后方可登录
- **角色体系**：普通用户（0）、管理员（1）
- **管理员功能**：用户审核、角色分配、密码重置、删除用户

### 2. 文件管理

- **文件上传**：支持任意格式文件上传，最大 1024MB
- **文件夹管理**：创建文件夹、目录层级浏览
- **文件操作**：重命名、删除、移动
- **逻辑删除**：删除的文件通过 `deleted` 字段标记，不物理删除

### 3. 在线预览

- **图片预览**：png、jpg、jpeg、gif、bmp、svg、webp、ico
- **PDF 预览**：浏览器内联展示
- **Office 文档预览**：Word（doc/docx）、Excel（xls/xlsx）通过 Apache POI 转换为 HTML 在线预览，保留段落、表格、加粗、颜色等格式

### 4. 公共盘共享

- **分享至公共盘**：将个人文件分享到公共盘，供所有用户查看
- **取消分享**：随时撤销公共盘分享
- **公共盘浏览**：查看所有用户分享的文件

### 5. 外链分享

- **生成分享链接**：为文件生成 8 位提取码的外链
- **提取码验证**：无需登录，凭提取码访问
- **外链下载**：通过提取码直接下载文件
- **访问次数统计**：记录外链被访问的次数

### 6. 容量管理

- **空间容量**：默认每用户 1GB 容量限制
- **容量统计**：实时统计已用空间
- **容量校验**：上传时校验剩余空间

---

## 四、数据库设计

数据库名：`cloud_disk`（utf8mb4），共 3 张核心表：

| 表名 | 说明 |
|------|------|
| `sys_user` | 用户表（含角色、审核状态、容量配额） |
| `disk_file` | 网盘文件表（含文件夹层级、公共盘标记） |
| `share_link` | 文件外部分享表（提取码、访问次数） |

### 关键字段说明

- `sys_user.space_limit`：存储总容量（字节），默认 1073741824（1GB）
- `sys_user.used_space`：已用存储（字节）
- `sys_user.status`：0=未审核，1=已审核
- `sys_user.role`：0=普通用户，1=管理员
- `disk_file.is_folder`：0=文件，1=文件夹
- `disk_file.parent_id`：父文件夹 ID，0 表示根目录
- `disk_file.is_shared`：0=未分享，1=已分享至公共盘
- `share_link.share_code`：8 位提取码
- 所有表均包含 `deleted` 字段，采用 MyBatis Plus 逻辑删除

---

## 五、环境要求与部署

### 环境要求

- JDK 1.8+
- Maven 3.6+
- MySQL 8.0+
- Node.js 14+（前端构建）

### 后端启动

1. 初始化数据库：
   ```bash
   mysql -u root -p < cloud-disk.sql
   ```
2. 修改 `cloud-disk-server/src/main/resources/application.yml` 中的数据库连接和文件上传路径：
   ```yaml
   spring:
     datasource:
       url: jdbc:mysql://localhost:3306/cloud_disk?...
       username: root
       password: 你的密码

   file:
     upload:
       base-path: D:/uploads/disk/
   ```
3. 启动后端：
   ```bash
   cd cloud-disk-server
   mvn spring-boot:run
   ```
   服务端口：`8089`，Context Path：`/cloud-disk`

### 前端启动

1. 安装依赖：
   ```bash
   cd cloud-disk-web
   npm install
   ```
2. 启动开发服务：
   ```bash
   npm run serve
   ```
   开发端口：`8081`

3. 生产构建：
   ```bash
   npm run build
   ```

### 初始化管理员账号

1. 先在前端注册用户名为 `admin` 的账号
2. 执行 SQL 赋予管理员角色并通过审核：
   ```sql
   UPDATE sys_user SET role = 1, status = 1 WHERE username = 'admin';
   ```

---

## 六、核心模块说明

### 后端模块

| 模块 | 说明 |
|------|------|
| `FileController` | 文件列表/上传/下载/删除/重命名/移动/预览/公共盘 |
| `ShareController` | 外链创建/提取码验证/外链下载 |
| `UserController` | 登录/注册/用户信息/管理员审核管理 |
| `PreviewService` | Office 文档转 HTML 在线预览（POI） |
| `FileService` | 文件业务逻辑（容量校验、目录管理） |
| `ShareService` | 分享业务逻辑（提取码生成、访问计数） |
| `UserService` | 用户业务逻辑（审核、角色、密码） |

### 前端模块

| 模块 | 说明 |
|------|------|
| `Login.vue` | 登录/注册页 |
| `Disk.vue` | 网盘主页面（文件列表/上传/目录管理） |
| `ShareAccess.vue` | 外链提取码访问页 |
| `UserManagement.vue` | 管理员用户审核管理页 |

---

## 七、接口说明

后端接口统一前缀：`/cloud-disk/api`

### 用户接口

| 接口 | 说明 |
|------|------|
| `POST /user/login` | 登录 |
| `POST /user/register` | 注册 |
| `GET /user/info` | 获取用户信息 |
| `GET /user/unapproved` | 查询未审核用户（管理员） |
| `GET /user/approved` | 查询已审核用户（管理员） |
| `POST /user/approve` | 审核通过用户（管理员） |
| `POST /user/setRole` | 设置用户角色（管理员） |
| `POST /user/resetPassword` | 重置密码（管理员） |
| `POST /user/delete` | 删除用户（管理员） |

### 文件接口

| 接口 | 说明 |
|------|------|
| `GET /file/list` | 获取文件列表 |
| `POST /file/upload` | 上传文件 |
| `POST /file/mkdir` | 创建文件夹 |
| `POST /file/delete` | 删除文件/文件夹 |
| `POST /file/rename` | 重命名 |
| `POST /file/move` | 移动文件 |
| `GET /file/folderTree` | 获取文件夹树 |
| `GET /file/download` | 下载文件 |
| `GET /file/preview` | 在线预览 |
| `POST /file/share` | 分享至公共盘 |
| `POST /file/unshare` | 取消公共盘分享 |
| `GET /file/public` | 公共盘文件列表 |
| `GET /file/space` | 容量信息 |

### 分享接口

| 接口 | 说明 |
|------|------|
| `POST /share/create` | 创建外链分享 |
| `GET /share/verify` | 验证提取码 |
| `GET /share/download` | 外链下载 |

---

## 八、注意事项

1. 后端默认文件上传目录为 `D:/uploads/disk/`，可在 `application.yml` 的 `file.upload.base-path` 配置修改。
2. 文件上传大小限制默认 1024MB，可通过 `spring.servlet.multipart` 配置调整。
3. 新注册用户需管理员审核（`status=1`）后方可登录。
4. Office 文档在线预览依赖 Apache POI，较大文档转换可能耗时较长。
5. 密码统一使用 BCrypt 加密，请勿直接在 SQL 中插入明文密码。
