const { app, BrowserWindow, Menu, dialog, ipcMain, Notification } = require('electron')
const { spawn } = require('node:child_process')
const { join } = require('node:path')
const { existsSync } = require('node:fs')
const { setTimeout: sleep } = require('node:timers/promises')
const config = require('./config.json')
const base = 'http://localhost:8080/demo6/'
const login = base + 'auth/login.xhtml'
const smoke = process.argv.includes('--portal-test')
let win
let connecting = false

function allowed(url) {
  try { return new URL(url).href.startsWith(base) } catch { return false }
}

async function reachable() {
  try {
    const result = await fetch(login, { signal: AbortSignal.timeout(3500), redirect: 'error' })
    return (await result.text()).includes('loginForm') && result.ok ? 'online' : 'missing'
  } catch { return 'down' }
}

function launch(command, args) {
  const child = spawn(command, args, { windowsHide: true, detached: true, stdio: 'ignore' })
  child.on('error', () => {})
  child.unref()
}

async function connect() {
  if (connecting) return
  connecting = true
  try {
    await win.loadFile(join(__dirname, 'loading.html'))
    let state = await reachable()
    if (state !== 'online' && !smoke) {
      if (state === 'down' && existsSync(config.cli)) {
        // GlassFish must decode domain.xml paths containing Turkish characters.
        launch(config.java, ['-Dfile.encoding=UTF-8', '-jar', config.cli, 'start-domain', config.domain])
      }
      const deadline = Date.now() + 90000
      while (Date.now() < deadline && state !== 'online') {
        const text = state === 'missing' ? 'Portal yükleniyor…' : 'Sunucu başlatılıyor…'
        await win.webContents.executeJavaScript(
          `document.querySelector('p').textContent = ${JSON.stringify(text)}`)
        await sleep(1000)
        state = await reachable()
      }
    }
    if (state !== 'online') throw Error(state === 'missing'
      ? 'GlassFish çalışıyor ancak demo6 giriş sayfası bulunamadı. Uygulamanın dağıtımını kontrol edin.'
      : 'GlassFish sunucusuna ulaşılamadı. domain_new ve 8080 bağlantısını kontrol edin.')
    await win.loadURL(login)
    if (smoke) {
      const ok = await win.webContents.executeJavaScript(
        "!!document.querySelector('#loginForm input[type=password]')")
      app.exit(ok ? 0 : 2)
    }
  } catch (error) {
    if (smoke) return app.exit(3)
    if (win.isDestroyed()) return
    const choice = await dialog.showMessageBox(win, { type: 'warning',
      message: 'Portal açılamadı', detail: error.message, buttons: ['Tekrar dene', 'Kapat'], cancelId: 1 })
    if (choice.response === 0) setImmediate(connect)
    else win.close()
  } finally { connecting = false }
}

async function ensureAssistant() {
  try {
    await fetch('http://127.0.0.1:8765/', { signal: AbortSignal.timeout(2000) })
  } catch {
    if (existsSync(config.python) && existsSync(config.server))
      launch(config.python, [config.server])
  }
}

if (!app.requestSingleInstanceLock()) app.exit(smoke ? 4 : 0)
else {
  app.on('second-instance', () => {
    if (!win) return
    if (win.isMinimized()) win.restore()
    win.focus()
  })
  app.on('window-all-closed', () => app.quit())
  app.whenReady().then(() => {
    app.setAppUserModelId('Yerel.SaglikPortali')
    Menu.setApplicationMenu(null)
    win = new BrowserWindow({
      width: 1380, height: 860, minWidth: 880, minHeight: 600,
      title: 'Sağlık Portalı', icon: join(__dirname, 'Asistan.ico'),
      backgroundColor: '#eff8f6', show: !smoke,
      webPreferences: { sandbox: true, contextIsolation: true, nodeIntegration: false,
        preload: join(__dirname, 'preload.js') }
    })
    const web = win.webContents
    web.session.setPermissionRequestHandler((_wc, _p, done) => done(false))
    web.session.setPermissionCheckHandler(() => false)
    web.setWindowOpenHandler(() => ({ action: 'deny' }))
    for (const event of ['will-navigate', 'will-redirect']) {
      web.on(event, (e, url) => { if (!allowed(url)) e.preventDefault() })
    }
    web.on('did-navigate', (_, url) => {
      if (url.startsWith(base + 'app/chat.xhtml')) ensureAssistant()
    })
    web.on('before-input-event', (event, key) => {
      if (key.type !== 'keyDown') return
      if (key.key === 'F5') { event.preventDefault(); web.reload() }
      if (key.alt && key.key === 'ArrowLeft' && web.navigationHistory.canGoBack())
        web.navigationHistory.goBack()
    })
    ipcMain.on('plan-update', event => {
      if (event.sender === web && event.senderFrame === web.mainFrame &&
          allowed(web.getURL()) && Notification.isSupported())
        new Notification({ title: 'Sağlık Portalı', body: 'Planınız güncellendi.' }).show()
    })
    if (smoke) setTimeout(() => app.exit(5), 45000)
    connect()
  })
}
