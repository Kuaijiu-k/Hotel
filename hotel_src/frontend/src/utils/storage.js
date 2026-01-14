/**
 * 本地存储工具类
 */

const STORAGE_PREFIX = 'hotel_'

export const storage = {
  /**
   * 设置本地存储
   */
  set(key, value) {
    const fullKey = STORAGE_PREFIX + key
    const data = JSON.stringify(value)
    localStorage.setItem(fullKey, data)
  },

  /**
   * 获取本地存储
   */
  get(key, defaultValue = null) {
    const fullKey = STORAGE_PREFIX + key
    const data = localStorage.getItem(fullKey)
    if (data) {
      try {
        return JSON.parse(data)
      } catch (e) {
        return data
      }
    }
    return defaultValue
  },

  /**
   * 移除本地存储
   */
  remove(key) {
    const fullKey = STORAGE_PREFIX + key
    localStorage.removeItem(fullKey)
  },

  /**
   * 清空本地存储
   */
  clear() {
    localStorage.clear()
  }
}

export const sessionStorage = {
  /**
   * 设置会话存储
   */
  set(key, value) {
    const fullKey = STORAGE_PREFIX + key
    const data = JSON.stringify(value)
    window.sessionStorage.setItem(fullKey, data)
  },

  /**
   * 获取会话存储
   */
  get(key, defaultValue = null) {
    const fullKey = STORAGE_PREFIX + key
    const data = window.sessionStorage.getItem(fullKey)
    if (data) {
      try {
        return JSON.parse(data)
      } catch (e) {
        return data
      }
    }
    return defaultValue
  },

  /**
   * 移除会话存储
   */
  remove(key) {
    const fullKey = STORAGE_PREFIX + key
    window.sessionStorage.removeItem(fullKey)
  },

  /**
   * 清空会话存储
   */
  clear() {
    window.sessionStorage.clear()
  }
}
