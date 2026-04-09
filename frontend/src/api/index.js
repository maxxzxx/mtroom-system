import request from '@/utils/request'

export const authApi = {
  login(data) {
    return request.post('/auth/login', data)
  },
  register(data) {
    return request.post('/auth/register', data)
  },
  getMe() {
    return request.get('/auth/me')
  },
  logout() {
    return request.post('/auth/logout')
  }
}

export const roomApi = {
  list(params) {
    return request.get('/rooms', { params })
  },
  checkinCodes() {
    return request.get('/rooms/checkin-codes')
  },
  detail(id) {
    return request.get(`/rooms/${id}`)
  },
  create(data) {
    return request.post('/rooms', data)
  },
  uploadImage(file) {
    const formData = new FormData()
    formData.append('file', file, file.name)
    return request.post('/rooms/upload-image', formData)
  },
  update(id, data) {
    return request.put(`/rooms/${id}`, data)
  },
  updateStatus(id, status) {
    return request.patch(`/rooms/${id}/status`, { status })
  },
  delete(id) {
    return request.delete(`/rooms/${id}`)
  }
}

export const roomRepairApi = {
  create(data) {
    return request.post('/room-repairs', data)
  },
  list(params) {
    return request.get('/room-repairs', { params })
  },
  mine(params) {
    return request.get('/room-repairs/mine', { params })
  },
  detail(id) {
    return request.get(`/room-repairs/${id}`)
  },
  handle(id, data) {
    return request.patch(`/room-repairs/${id}/handle`, data)
  }
}

export const reservationApi = {
  create(data) {
    return request.post('/reservations', data)
  },
  mine(params) {
    return request.get('/reservations/mine', { params })
  },
  list(params) {
    return request.get('/reservations', { params })
  },
  detail(id) {
    return request.get(`/reservations/${id}`)
  },
  cancel(id, reason) {
    return request.patch(`/reservations/${id}/cancel`, { reason })
  },
  checkin(id, checkinCode) {
    return request.post(`/reservations/${id}/checkin`, { checkinCode })
  },
  getOccupiedTimes(roomId, bookingDate) {
    return request.get('/reservations/occupied-times', { params: { roomId, bookingDate } })
  },
  getCalendar(startDate, endDate) {
    return request.get('/reservations/calendar', { params: { startDate, endDate } })
  }
}

export const approvalApi = {
  pending(params) {
    return request.get('/approvals/pending', { params })
  },
  approve(data) {
    return request.post('/approvals', data)
  },
  deductCredit(data) {
    return request.post('/approvals/credit-deduct', data)
  }
}

export const notificationApi = {
  list(params) {
    return request.get('/notifications', { params })
  },
  read(id) {
    return request.patch(`/notifications/${id}/read`)
  },
  readAll() {
    return request.patch('/notifications/read-all')
  }
}

export const announcementApi = {
  list(params) {
    return request.get('/announcements', { params })
  },
  detail(id) {
    return request.get(`/announcements/${id}`)
  },
  publish(data) {
    return request.post('/announcements', data)
  },
  adminList(params) {
    return request.get('/announcements/admin', { params })
  },
  adminUpdate(id, data) {
    return request.put(`/announcements/admin/${id}`, data)
  },
  adminSetTop(id, top) {
    return request.patch(`/announcements/admin/${id}/top`, null, { params: { top } })
  },
  adminRemindAll(id) {
    return request.post(`/announcements/admin/${id}/remind-all`)
  },
  adminDelete(id) {
    return request.delete(`/announcements/admin/${id}`)
  }
}

export const statsApi = {
  roomUsage(params) {
    return request.get('/stats/rooms/usage', { params })
  },
  bookingDaily(params) {
    return request.get('/stats/reservations/daily', { params })
  },
  bookingMonthly(params) {
    return request.get('/stats/reservations/monthly', { params })
  },
  approvalRate(params) {
    return request.get('/stats/approvals/rate', { params })
  },
  roomFrequency(params) {
    return request.get('/stats/rooms/frequency', { params })
  }
}

export const userApi = {
  myProfile() {
    return request.get('/users/me')
  },
  updateMyProfile(data) {
    return request.put('/users/me', data)
  },
  updateMyPassword(data) {
    return request.put('/users/me/password', data)
  },
  list(params) {
    return request.get('/users', { params })
  },
  updateUser(id, data) {
    return request.patch(`/users/${id}`, data)
  },
  deductCredit(id, data) {
    return request.post(`/users/${id}/credit-deduct`, data)
  },
  addCredit(id, data) {
    return request.post(`/users/${id}/credit-add`, data)
  },
  updateBlacklist(id, data) {
    return request.patch(`/users/${id}/blacklist`, data)
  },
  roles() {
    return request.get('/roles')
  },
  createRole(data) {
    return request.post('/roles', data)
  },
  deleteRole(id, transferToUser = false) {
    return request.delete(`/roles/${id}`, { params: { transferToUser } })
  }
}

export const rolePermissionApi = {
  meta() {
    return request.get('/role-permissions/meta')
  },
  detail(roleId) {
    return request.get(`/role-permissions/${roleId}`)
  },
  update(roleId, permissionCodes) {
    return request.put(`/role-permissions/${roleId}`, { permissionCodes })
  }
}

export const aiApi = {
  chat(data) {
    return request.post('/ai/chat', data)
  },
  recommendReservation(data) {
    return request.post('/ai/reservation/recommend', data)
  },
  confirmReservation(data) {
    return request.post('/ai/reservation/confirm', data)
  },
  getChats(params) {
    return request.get('/ai/chats', { params })
  },
  getConversation(conversationId) {
    return request.get(`/ai/conversations/${conversationId}`)
  },
  deleteConversation(conversationId) {
    return request.delete(`/ai/conversations/${conversationId}`)
  },
  clearAllChats() {
    return request.delete('/ai/chats/all')
  }
}

export const forumApi = {
  posts(params) {
    return request.get('/forum/posts', { params })
  },
  detail(id) {
    return request.get(`/forum/posts/${id}`)
  },
  createPost(data) {
    return request.post('/forum/posts', data)
  },
  addComment(id, data) {
    return request.post(`/forum/posts/${id}/comments`, data)
  },
  toggleLike(id) {
    return request.post(`/forum/posts/${id}/like`)
  },
  toggleFavorite(id) {
    return request.post(`/forum/posts/${id}/favorite`)
  },
  adminDeletePost(id) {
    return request.delete(`/forum/admin/posts/${id}`)
  },
  adminSetTop(id, top) {
    return request.patch(`/forum/admin/posts/${id}/top`, null, { params: { top } })
  },
  adminDeleteComment(id) {
    return request.delete(`/forum/admin/comments/${id}`)
  }
}