import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  function setToken(newToken) {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }

  function setUserInfo(info) {
    const normalized = {
      ...(info || {}),
      roles: Array.isArray(info?.roles) ? info.roles : [],
      permissions: Array.isArray(info?.permissions) ? info.permissions : []
    }
    userInfo.value = normalized
    localStorage.setItem('userInfo', JSON.stringify(normalized))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  function hasRole(role) {
    return userInfo.value?.roles?.includes(role) || false
  }

  function hasAnyRole(roles) {
    if (!roles || roles.length === 0) return true
    return roles.some(role => hasRole(role))
  }

  function hasPermission(permission) {
    if (hasRole('ADMIN')) return true
    return userInfo.value?.permissions?.includes(permission) || false
  }

  function hasAnyPermission(permissions) {
    if (!permissions || permissions.length === 0) return true
    return permissions.some(permission => hasPermission(permission))
  }

  return {
    token,
    userInfo,
    setToken,
    setUserInfo,
    logout,
    hasRole,
    hasAnyRole,
    hasPermission,
    hasAnyPermission
  }
})
