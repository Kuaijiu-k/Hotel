/**
 * 预加载脚本 - 运行在渲染进程启动前
 * 可以访问 Node.js API 和部分 Electron API
 * 使用 contextBridge 安全地暴露 API 给渲染进程
 */

const { contextBridge, ipcRenderer } = require('electron')

// 定义允许的通道
const validSendChannels = [
  'window-min',
  'window-max',
  'window-close'
]

const validReceiveChannels = [
  'main-process-message'
]

const validInvokeChannels = [
  'ping',
  'app-info',
  'open-external',
  'select-folder',
  'select-file',
  'show-message'
]

// 暴露 API 给渲染进程
const electronAPI = {
  // ========== 窗口控制 ==========
  
  /**
   * 发送消息到主进程
   * @param {string} channel - 通道名称
   * @param {any} data - 数据
   */
  send: (channel, data) => {
    if (validSendChannels.includes(channel)) {
      ipcRenderer.send(channel, data)
    } else {
      console.warn(`Invalid send channel: ${channel}`)
    }
  },

  /**
   * 接收来自主进程的消息
   * @param {string} channel - 通道名称
   * @param {function} func - 回调函数
   */
  on: (channel, func) => {
    if (validReceiveChannels.includes(channel)) {
      // 故意剥离 event，因为它包含 sender
      const subscription = (event, ...args) => func(...args)
      ipcRenderer.on(channel, subscription)
      
      // 返回取消订阅的函数
      return () => {
        ipcRenderer.removeListener(channel, subscription)
      }
    } else {
      console.warn(`Invalid receive channel: ${channel}`)
    }
  },

  /**
   * 调用主进程方法并获取返回值
   * @param {string} channel - 通道名称
   * @param {any} data - 数据
   * @returns {Promise<any>}
   */
  invoke: async (channel, data) => {
    if (validInvokeChannels.includes(channel)) {
      return await ipcRenderer.invoke(channel, data)
    } else {
      console.warn(`Invalid invoke channel: ${channel}`)
      return Promise.reject(new Error(`Invalid channel: ${channel}`))
    }
  },

  // ========== 窗口操作 ==========
  
  windowMinimize: () => ipcRenderer.send('window-min'),
  windowMaximize: () => ipcRenderer.send('window-max'),
  windowClose: () => ipcRenderer.send('window-close'),

  // ========== 应用信息 ==========
  
  getAppInfo: () => ipcRenderer.invoke('app-info'),
  
  // ========== 系统对话框 ==========
  
  openExternal: (url) => ipcRenderer.invoke('open-external', url),
  selectFolder: () => ipcRenderer.invoke('select-folder'),
  selectFile: (options) => ipcRenderer.invoke('select-file', options),
  showMessage: (options) => ipcRenderer.invoke('show-message', options),

  // ========== 版本信息 ==========
  
  versions: {
    node: () => process.versions.node,
    chrome: () => process.versions.chrome,
    electron: () => process.versions.electron,
    v8: () => process.versions.v8
  },

  // ========== 平台信息 ==========
  
  platform: process.platform,
  arch: process.arch
}

// 使用 contextBridge 安全地暴露 API
try {
  contextBridge.exposeInMainWorld('electronAPI', electronAPI)
  console.log('ElectronAPI exposed successfully')
} catch (error) {
  console.error('Failed to expose electronAPI:', error)
}

// DOMContentLoaded 事件监听
window.addEventListener('DOMContentLoaded', () => {
  console.log('Preload script loaded successfully')
  
  // 替换版本信息（如果页面中有相应元素）
  const replaceText = (selector, text) => {
    const element = document.getElementById(selector)
    if (element) element.innerText = text
  }

  for (const dependency of ['chrome', 'node', 'electron']) {
    replaceText(`${dependency}-version`, process.versions[dependency])
  }
})