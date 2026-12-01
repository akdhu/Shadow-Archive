import VueRouter from 'vue-router'

const router = new VueRouter({
  routes: [
    {
      name: 'Login',
      path: '/login',
      component: () => import('../views/login.vue'),
    },
    {
      path: '/signUp',
      component: () => import('../views/signUp.vue'),
      meta: { requiresAuth: false },
    },
    {
      name: 'Index',
      path: '/',
      component: () => import('../views/index.vue'),
      children: [
        {
          name: 'Home',
          path: '/',
          component: () => import('../routeComponents/home.vue'),
        },
        {
          name: 'FilmManager',
          path: '/filmManagement',
          component: () => import('../routeComponents/filmManager.vue'),
          meta: { requiresAuth: true },
        },
        {
          name: 'FilmSchedule',
          path: '/filmSchedule',
          component: () => import('../routeComponents/FilmSchedule.vue'),
          meta: { requiresAuth: true },
        },
        {
          name: 'SearchAll',
          path: '/searchAll',
          component: () => import('../routeComponents/filmList.vue'),
        },
      ],
      meta: { requiresAuth: false },
    },
    {
      name: 'PurchasePage',
      path: '/purchasePage',
      component: () => import('../views/PurchasePage.vue'),
      meta: { requiresAuth: true },
    },
    {
      name: 'PaymentPage',
      path: '/paymentPage',
      component: () => import('../views/PaymentPage.vue'),
      meta: { requiresAuth: true },
    },
    {
      name: 'FilmDetail',
      path: '/filmDetail/:id',
      component: () => import('../views/filmDetail.vue'),
      meta: { requiresAuth: false },
    },
    {
      name: 'MyOrder',
      path: '/order',
      component: () => import('../views/myOrder.vue'),
      meta: { requiresAuth: true },
    }
  ]
});
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('accessToken');
  // 判断是否需要登录
  if (!to.meta.requiresAuth) {
    return next()
  }
  // 需要登录判断没有token时跳转登录页
  if (!token) {
    return next({ path: '/login' })
  }
  // 有token时判断角色不是管理员直接跳转首页
  if (to.name === 'FilmManager') {
    return token ? next() : next({ path: '/' })
  }

  return next({});

});

export default router;