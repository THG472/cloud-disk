import Vue from 'vue';
import VueRouter from 'vue-router';

Vue.use(VueRouter);

const routes = [
  {
    path: '/',
    redirect: '/login'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/disk',
    name: 'Disk',
    component: () => import('../views/Disk.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/user-management',
    name: 'UserManagement',
    component: () => import('../views/UserManagement.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/share-access',
    name: 'ShareAccess',
    component: () => import('../views/ShareAccess.vue')
  }
];

const router = new VueRouter({
  mode: 'hash',
  routes
});

router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth) {
    const user = sessionStorage.getItem('diskUser');
    if (!user) {
      next('/login');
    } else {
      next();
    }
  } else {
    next();
  }
});

export default router;
