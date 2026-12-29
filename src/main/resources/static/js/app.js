async function checkServerHealth() {
    const statusEl = document.getElementById("server-status");
    try {
        const response = await fetch("/api/health");
        if (!response.ok) {
            throw new Error(`HTTP ${response.status}`);
        }
        const data = await response.json();
        statusEl.textContent = `Сервер работает (${data.status}) • ${data.service}`;
        statusEl.classList.add("ok");
    } catch (error) {
        statusEl.textContent = "Ошибка подключения к серверу";
        statusEl.classList.add("err");
    }
}

document.addEventListener("DOMContentLoaded", checkServerHealth);
