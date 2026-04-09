import { createRouter, createWebHistory } from 'vue-router'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/home',
    meta: { requiresAuth: true },
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue')
      },
      {
        path: 'rooms',
        name: 'Rooms',
        component: () => import('@/views/Room/List.vue'),
        meta: { permissions: ['room.view'] }
      },
      {
        path: 'reservations',
        name: 'Reservations',
        component: () => import('@/views/Reservation/MyList.vue'),
        meta: { permissions: ['reservation.mine'] }
      },
      {
        path: 'reservations/create',
        name: 'CreateReservation',
        component: () => import('@/views/Reservation/Create.vue'),
        meta: { permissions: ['reservation.create'] }
      },
      {
        path: 'calendar',
        name: 'Calendar',
        component: () => import('@/views/Calendar/Index.vue'),
        meta: { permissions: ['calendar.view'] }
      },
      {
        path: 'checkin-board',
        name: 'CheckinBoard',
        component: () => import('@/views/Public/CheckinBoard.vue'),
        meta: { permissions: ['checkin.board.view'] }
      },
      {
        path: 'forum',
        name: 'Forum',
        component: () => import('@/views/Forum/Index.vue'),
        meta: { permissions: ['forum.use'] }
      },
      {
        path: 'forum/:id',
        name: 'ForumDetail',
        component: () => import('@/views/Forum/Detail.vue'),
        meta: { permissions: ['forum.use'] }
      },
      {
        path: 'forum-manage',
        name: 'ForumManage',
        component: () => import('@/views/Forum/Admin.vue'),
        meta: { roles: ['ADMIN'], permissions: ['forum.manage'] }
      },
      {
        path: 'approvals',
        name: 'Approvals',
        component: () => import('@/views/Approval/List.vue'),
        meta: { roles: ['APPROVER', 'ADMIN'], permissions: ['approval.manage'] }
      },
      {
        path: 'room-repairs',
        name: 'RoomRepairs',
        component: () => import('@/views/RoomRepair/List.vue'),
        meta: { roles: ['APPROVER', 'ADMIN'], permissions: ['repair.approve'] }
      },
      {
        path: 'my-room-repairs',
        name: 'MyRoomRepairs',
        component: () => import('@/views/RoomRepair/MyList.vue'),
        meta: { permissions: ['repair.mine'] }
      },
      {
        path: 'announcements',
        name: 'Announcements',
        component: () => import('@/views/Announcement/List.vue'),
        meta: { permissions: ['announcement.view'] }
      },
      {
        path: 'announcements/:id',
        name: 'AnnouncementDetail',
        component: () => import('@/views/Announcement/Detail.vue'),
        meta: { permissions: ['announcement.view'] }
      },
      {
        path: 'announcement-manage',
        name: 'AnnouncementManage',
        component: () => import('@/views/Announcement/Admin.vue'),
        meta: { roles: ['ADMIN'], permissions: ['announcement.manage'] }
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/views/Notification/List.vue'),
        meta: { permissions: ['notification.view'] }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/User/Profile.vue'),
        meta: { permissions: ['profile.manage'] }
      },
      {
        path: 'stats',
        name: 'Stats',
        component: () => import('@/views/Stats/Dashboard.vue'),
        meta: { permissions: ['stats.view'] }
      },
      {
        path: 'users',
        name: 'Users',
        component: () => import('@/views/User/List.vue'),
        meta: { roles: ['APPROVER', 'ADMIN'], permissions: ['user.manage'] }
      },
      {
        path: 'room-manage',
        name: 'RoomManage',
        component: () => import('@/views/Room/Manage.vue'),
        meta: { permissions: ['room.manage'] }
      },
      {
        path: 'role-permissions',
        name: 'RolePermissions',
        component: () => import('@/views/User/RolePermission.vue'),
        meta: { roles: ['ADMIN'], permissions: ['role.manage'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

let meSynced = false

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()

  if (!userStore.token) {
    meSynced = false
  }

  if (to.meta.requiresAuth !== false && userStore.token && !meSynced) {
    try {
      const me = await authApi.getMe()
      userStore.setUserInfo(me)
      meSynced = true
    } catch (error) {
      userStore.logout()
      next('/login')
      return
    }
  }
  
  if (to.meta.requiresAuth !== false && !userStore.token) {
    next('/login')
  } else if (to.meta.permissions && !userStore.hasAnyPermission(to.meta.permissions)) {
    next('/')
  } else if (to.meta.roles && !userStore.hasAnyRole(to.meta.roles)) {
    next('/')
  } else {
    next()
  }
})

export default router
