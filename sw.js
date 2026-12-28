// Service worker нужен только для уведомлений: на Android Chrome показывает
// их лишь через него. Запросы не перехватываем и ничего не кэшируем,
// чтобы не мешать автообновлению сайта.

self.addEventListener("install", () => self.skipWaiting());
self.addEventListener("activate", (e) => e.waitUntil(self.clients.claim()));

// Тап по уведомлению: открыть приложение и переключиться на нужную вкладку
self.addEventListener("notificationclick", (e) => {
  e.notification.close();
  const tab = e.notification.data && e.notification.data.tab;
  e.waitUntil(
    (async () => {
      const list = await self.clients.matchAll({ type: "window", includeUncontrolled: true });
      for (const c of list) {
        c.postMessage({ tab });
        if ("focus" in c) return c.focus();
      }
      return self.clients.openWindow("./");
    })()
  );
});
