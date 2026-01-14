const { app, BrowserWindow, ipcMain, Menu, dialog, shell, session } = require('electron')
const path = require('path')

// 设置环境变量
process.env.DIST = path.join(__dirname, '../dist')
process.env.VITE_PUBLIC = app.isPackaged
  ? process.env.DIST
  : path.join(process.env.DIST, '../public')

let win = null
const VITE_DEV_SERVER_URL = process.env['VITE_DEV_SERVER_URL']
const isDev = process.env.NODE_ENV === 'development' || !app.isPackaged

/**
 * 创建主窗口
 */
function createWindow() {
  // 创建浏览器窗口
  win = new BrowserWindow({
    title: '民宿入住管理系统',
    width: 1400,
    height: 900,
    minWidth: 1200,
    minHeight: 700,
    center: true,
    show: false, // 初始不显示，等待加载完成后显示
    frame: true,
    backgroundColor: '#ffffff',
    icon: path.join(__dirname, '../build/icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      nodeIntegration: false, // 安全设置
      contextIsolation: true,  // 启用上下文隔离
      webSecurity: !isDev,     // 开发环境关闭跳过CORS
      devTools: true
    }
  })

  // 窗口准备好后显示，避免闪烁
  win.once('ready-to-show', () => {
    win.show()
    win.focus()
  })

  // 打开外部链接时使用默认浏览器
  win.webContents.setWindowOpenHandler(({ url }) => {
    shell.openExternal(url)
    return { action: 'deny' }
  })

  // 监听渲染进程完成加载
  win.webContents.on('did-finish-load', () => {
    win?.webContents.send('main-process-message', {
      message: 'Hello from main process!',
      time: new Date().toLocaleString(),
      env: isDev ? 'development' : 'production'
    })
  })

  // 加载应用
  if (VITE_DEV_SERVER_URL) {
    win.loadURL(VITE_DEV_SERVER_URL)
    // 开发环境打开调试工具
    win.webContents.openDevTools()
  } else {
    // 生产环境加载本地文件
    win.loadFile(path.join(process.env.DIST, 'index.html'))
  }

  // 监听窗口关闭事件
  win.on('closed', () => {
    win = null
  })
}

/**
 * 创建应用菜单
 */
function createMenu() {
  const template = [
    {
      label: '文件',
      submenu: [
        {
          label: '退出',
          accelerator: 'CmdOrCtrl+Q',
          click: () => {
            app.quit()
          }
        }
      ]
    },
    {
      label: '编辑',
      submenu: [
        { label: '撤销', accelerator: 'CmdOrCtrl+Z', role: 'undo' },
        { label: '重做', accelerator: 'Shift+CmdOrCtrl+Z', role: 'redo' },
        { type: 'separator' },
        { label: '剪切', accelerator: 'CmdOrCtrl+X', role: 'cut' },
        { label: '复制', accelerator: 'CmdOrCtrl+C', role: 'copy' },
        { label: '粘贴', accelerator: 'CmdOrCtrl+V', role: 'paste' },
        { label: '全选', accelerator: 'CmdOrCtrl+A', role: 'selectAll' }
      ]
    },
    {
      label: '视图',
      submenu: [
        { label: '重新加载', accelerator: 'CmdOrCtrl+R', role: 'reload' },
        { label: '强制重新加载', accelerator: 'CmdOrCtrl+Shift+R', role: 'forceReload' },
        { label: '切换开发者工具', accelerator: 'CmdOrCtrl+Shift+I', role: 'toggleDevTools' },
        { type: 'separator' },
        { label: '实际大小', accelerator: 'CmdOrCtrl+0', role: 'resetZoom' },
        { label: '放大', accelerator: 'CmdOrCtrl+Plus', role: 'zoomIn' },
        { label: '缩小', accelerator: 'CmdOrCtrl+-', role: 'zoomOut' },
        { type: 'separator' },
        { label: '全屏', accelerator: 'F11', role: 'togglefullscreen' }
      ]
    },
    {
      label: '窗口',
      submenu: [
        { label: '最小化', accelerator: 'CmdOrCtrl+M', role: 'minimize' },
        { label: '关闭', accelerator: 'CmdOrCtrl+W', role: 'close' }
      ]
    },
    {
      label: '帮助',
      submenu: [
        {
          label: '关于',
          click: async () => {
            await dialog.showMessageBox({
              type: 'info',
              title: '关于',
              message: '民宿入住管理系统',
              detail: `版本: 1.0.0
作者: Hotel Management Team
Electron: ${process.versions.electron}
Chrome: ${process.versions.chrome}
Node.js: ${process.versions.node}`
            })
          }
        }
      ]
    }
  ]

  const menu = Menu.buildFromTemplate(template)
  Menu.setApplicationMenu(menu)
}

// 禁用硬件加速以提高兼容性
// app.disableHardwareAcceleration()

// 单实例锁，防止多开
const gotTheLock = app.requestSingleInstanceLock()

if (!gotTheLock) {
  app.quit()
} else {
  app.on('second-instance', () => {
    // 当运行第二个实例时，将会聚焦到现有窗口
    if (win) {
      if (win.isMinimized()) win.restore()
      win.focus()
    }
  })

  // Electron 会在初始化完成并且准备好创建浏览器窗口时调用这个方法
  app.whenReady().then(() => {
    // 配置地理位置权限 - 自动允许
    session.defaultSession.setPermissionRequestHandler((webContents, permission, callback) => {
      if (permission === 'geolocation') {
        callback(true) // 允许地理位置权限
      } else {
        callback(true) // 其他权限也允许
      }
    })

    createWindow()
    createMenu()

    app.on('activate', () => {
      // 在 macOS 上，当点击 dock 图标并且没有其他窗口打开时，
      // 通常在应用程序中重新创建一个窗口。
      if (BrowserWindow.getAllWindows().length === 0) {
        createWindow()
      }
    })
  })
}

// 当所有窗口都关闭时退出应用程序，但在 macOS 上除外。
app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') {
    app.quit()
    win = null
  }
})

// =========================
// IPC 主进程监听器
// =========================

// Ping-Pong 示例
ipcMain.handle('ping', async () => {
  return 'pong'
})

// 窗口控制
ipcMain.on('window-min', () => {
  win?.minimize()
})

ipcMain.on('window-max', () => {
  if (win?.isMaximized()) {
    win.unmaximize()
  } else {
    win?.maximize()
  }
})

ipcMain.on('window-close', () => {
  win?.close()
})

// 获取应用信息
ipcMain.handle('app-info', async () => {
  return {
    name: app.getName(),
    version: app.getVersion(),
    path: app.getPath('userData'),
    isPackaged: app.isPackaged
  }
})

// 打开外部链接
ipcMain.handle('open-external', async (event, url) => {
  await shell.openExternal(url)
})

// 选择文件夹
ipcMain.handle('select-folder', async () => {
  const result = await dialog.showOpenDialog(win, {
    properties: ['openDirectory']
  })
  return result.filePaths
})

// 选择文件
ipcMain.handle('select-file', async (event, options = {}) => {
  const result = await dialog.showOpenDialog(win, {
    properties: ['openFile'],
    filters: options.filters || []
  })
  return result.filePaths
})

// 显示消息框
ipcMain.handle('show-message', async (event, options) => {
  return await dialog.showMessageBox(win, options)
})

// 错误处理
process.on('uncaughtException', (error) => {
  console.error('Uncaught Exception:', error)
})

process.on('unhandledRejection', (error) => {
  console.error('Unhandled Rejection:', error)
})