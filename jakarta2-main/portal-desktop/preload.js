const { ipcRenderer } = require('electron')
window.addEventListener('DOMContentLoaded', () => {
  const schedule = () => document.getElementById('liveSchedule')
  if (!schedule() || !document.getElementById('planEndpoint')) return
  let previous = schedule().textContent.trim()
  let timer
  new MutationObserver(() => {
    clearTimeout(timer)
    timer = setTimeout(() => {
      const current = schedule()?.textContent.trim()
      if (current === undefined || current === previous) return
      previous = current
      ipcRenderer.send('plan-update')
    }, 350)
  }).observe(document.body, { subtree: true, childList: true, characterData: true })
})
