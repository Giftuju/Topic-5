import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import MainLayout from '../layouts/MainLayout.vue'

const ALL_ROLES = ['STUDENT', 'INSTRUCTOR', 'ADMIN']

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: '', name: 'home', component: { template: '<div />' } },
      {
        path: 'search',
        name: 'search',
        component: () => import('../views/student/StudentSearchView.vue'),
        meta: { roles: ALL_ROLES }
      },
      {
        path: 'courses',
        name: 'courses',
        component: () => import('../views/student/CoursesView.vue'),
        meta: { roles: ALL_ROLES }
      },
      {
        path: 'history',
        name: 'history',
        component: () => import('../views/student/HistoryView.vue'),
        meta: { roles: ALL_ROLES }
      },
      {
        path: 'faqs',
        name: 'faqs',
        component: () => import('../views/student/FaqBrowseView.vue'),
        meta: { roles: ALL_ROLES }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('../views/ProfileView.vue'),
        meta: { roles: ALL_ROLES }
      },
      {
        path: 'instructor',
        name: 'instructor-dashboard',
        component: () => import('../views/instructor/InstructorDashboard.vue'),
        meta: { roles: ['INSTRUCTOR'] }
      },
      {
        path: 'instructor/documents',
        name: 'instructor-documents',
        component: () => import('../components/DocumentManagement.vue'),
        meta: { roles: ['INSTRUCTOR', 'ADMIN'] }
      },
      {
        path: 'instructor/faqs',
        name: 'instructor-faqs',
        component: () => import('../components/FaqManagement.vue'),
        meta: { roles: ['INSTRUCTOR', 'ADMIN'] }
      },
      {
        path: 'low-satisfaction',
        name: 'low-satisfaction',
        component: () => import('../views/instructor/LowSatisfactionView.vue'),
        meta: { roles: ['INSTRUCTOR', 'ADMIN'] }
      },
      {
        path: 'admin',
        name: 'admin-dashboard',
        component: () => import('../views/admin/AdminDashboard.vue'),
        meta: { roles: ['ADMIN'] }
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('../views/admin/UsersView.vue'),
        meta: { roles: ['ADMIN'] }
      },
      {
        path: 'admin/categories',
        name: 'admin-categories',
        component: () => import('../views/admin/CategoriesView.vue'),
        meta: { roles: ['ADMIN'] }
      },
      {
        path: 'admin/courses',
        name: 'admin-courses',
        component: () => import('../views/admin/AdminCoursesView.vue'),
        meta: { roles: ['ADMIN'] }
      },
      {
        path: 'admin/documents',
        name: 'admin-documents',
        component: () => import('../components/DocumentManagement.vue'),
        meta: { roles: ['ADMIN'] }
      },
      {
        path: 'admin/faqs',
        name: 'admin-faqs',
        component: () => import('../components/FaqManagement.vue'),
        meta: { roles: ['ADMIN'] }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

/**
 * Navigation guard:
 * - public pages are open (login redirects signed-in users to their home page);
 * - protected pages require a token and a loaded profile;
 * - pages with meta.roles are only reachable by those roles (the backend enforces the same rules).
 */
router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (to.meta.public) {
    if (auth.isAuthenticated && to.name === 'login') {
      try {
        if (!auth.user) await auth.fetchMe()
        return auth.homePath
      } catch {
        auth.logout()
      }
    }
    return true
  }

  if (!auth.isAuthenticated) {
    return { name: 'login', query: to.fullPath && to.fullPath !== '/' ? { redirect: to.fullPath } : {} }
  }

  if (!auth.user) {
    try {
      await auth.fetchMe()
    } catch {
      auth.logout()
      return { name: 'login' }
    }
  }

  if (to.name === 'home') {
    return auth.homePath
  }

  if (to.meta.roles && !to.meta.roles.includes(auth.role)) {
    return auth.homePath
  }
  return true
})

export default router
