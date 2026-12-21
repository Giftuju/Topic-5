<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { roleLabel, roleTagType } from '../utils/format'
import {
  ChatLineSquare,
  Clock,
  Document,
  Folder,
  FolderOpened,
  Odometer,
  Reading,
  Search,
  User,
  Warning
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const menusByRole = {
  STUDENT: [
    { path: '/search', label: 'Ask / Search', icon: Search },
    { path: '/faqs', label: 'Course FAQs', icon: ChatLineSquare },
    { path: '/courses', label: 'Course Materials', icon: Reading },
    { path: '/history', label: 'My History', icon: Clock }
  ],
  INSTRUCTOR: [
    { path: '/instructor', label: 'Dashboard', icon: Odometer },
    { path: '/instructor/documents', label: 'My Documents', icon: Document },
    { path: '/instructor/faqs', label: 'FAQ Management', icon: ChatLineSquare },
    { path: '/low-satisfaction', label: 'Low Satisfaction', icon: Warning },
    { path: '/search', label: 'Knowledge Search', icon: Search }
  ],
  ADMIN: [
    { path: '/admin', label: 'Dashboard', icon: Odometer },
    { path: '/admin/users', label: 'Users', icon: User },
    { path: '/admin/categories', label: 'Categories', icon: FolderOpened },
    { path: '/admin/courses', label: 'Courses', icon: Reading },
    { path: '/admin/documents', label: 'Document Repository', icon: Folder },
    { path: '/admin/faqs', label: 'FAQ Management', icon: ChatLineSquare },
    { path: '/low-satisfaction', label: 'Low Satisfaction', icon: Warning }
  ]
}

const menuItems = computed(() => menusByRole[auth.role] || [])
const pageTitle = computed(() => menuItems.value.find((item) => item.path === route.path)?.label || 'CourseQ')

function onCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    auth.logout()
    router.push('/login')
  }
}
</script>

<template>
  <el-container class="cq-layout">
    <el-aside width="236px" class="cq-aside">
      <div class="cq-brand">
        <div class="cq-brand__name">Course<span>Q</span></div>
        <div class="cq-brand__tagline">Course Material Q&amp;A &amp; Knowledge Retrieval</div>
      </div>
      <el-menu class="cq-menu" :default-active="route.path" router>
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="cq-header">
        <div class="cq-header__title">{{ pageTitle }}</div>
        <el-dropdown trigger="click" @command="onCommand">
          <span class="cq-header__user">
            <el-avatar :size="30" style="background: #2b5aa7">{{ (auth.user?.fullName || '?').charAt(0) }}</el-avatar>
            <span>{{ auth.user?.fullName }}</span>
            <el-tag size="small" :type="roleTagType(auth.role)" effect="light">{{ roleLabel(auth.role) }}</el-tag>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">My Profile</el-dropdown-item>
              <el-dropdown-item divided command="logout">Sign out</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="cq-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>
