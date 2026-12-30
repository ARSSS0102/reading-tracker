// ====== Reading Tracker Frontend ======

const STATUS_LABELS = {
    READING: "Читаю",
    COMPLETED: "Завершено",
    ON_HOLD: "Отложено",
    DROPPED: "Брошено",
    PLAN_TO_READ: "В планах"
};

const TYPE_LABELS = {
    MANGA: "Манга",
    NOVEL: "Веб-новелла",
    MANHWA: "Манхва",
    MANHUA: "Маньхуа"
};

let currentStatusFilter = "";
let detailsTitleId = null;

// ====== Утилиты ======
function escapeHtml(str) {
    if (str === null || str === undefined) return "";
    return String(str)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function showToast(message) {
    const toast = document.getElementById("toast");
    toast.textContent = message;
    toast.classList.remove("hidden");
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => toast.classList.add("hidden"), 2500);
}

async function api(url, options = {}) {
    const res = await fetch(url, {
        headers: { "Content-Type": "application/json", ...(options.headers || {}) },
        ...options
    });
    if (!res.ok) {
        let msg = `Ошибка ${res.status}`;
        try {
            const err = await res.json();
            if (err.message) msg = err.message;
        } catch (e) { /* ignore */ }
        throw new Error(msg);
    }
    if (res.status === 204) return null;
    return res.json();
}

function formatDate(iso) {
    if (!iso) return "";
    const d = new Date(iso);
    return d.toLocaleDateString("ru-RU", { day: "2-digit", month: "2-digit", year: "numeric" });
}

// ====== Здоровье сервера ======
async function checkServerHealth() {
    const statusEl = document.getElementById("server-status");
    try {
        const data = await api("/api/health");
        statusEl.textContent = `Сервер работает (${data.status})`;
        statusEl.classList.add("ok");
    } catch (e) {
        statusEl.textContent = "Ошибка подключения к серверу";
        statusEl.classList.add("err");
    }
}

// ====== Вкладки ======
document.querySelectorAll(".tab").forEach(btn => {
    btn.addEventListener("click", () => {
        document.querySelectorAll(".tab").forEach(b => b.classList.remove("active"));
        document.querySelectorAll(".tab-content").forEach(c => c.classList.remove("active"));
        btn.classList.add("active");
        document.getElementById(`tab-${btn.dataset.tab}`).classList.add("active");
        if (btn.dataset.tab === "analytics") loadAnalytics();
    });
});

// ====== Фильтры ======
document.querySelectorAll(".filter-btn").forEach(btn => {
    btn.addEventListener("click", () => {
        document.querySelectorAll(".filter-btn").forEach(b => b.classList.remove("active"));
        btn.classList.add("active");
        currentStatusFilter = btn.dataset.status;
        loadTitles();
    });
});

// ====== Загрузка и отрисовка тайтлов ======
async function loadTitles() {
    const url = currentStatusFilter ? `/api/titles?status=${currentStatusFilter}` : "/api/titles";
    const titles = await api(url);
    renderTitles(titles);
}

function renderTitles(titles) {
    const list = document.getElementById("titles-list");
    const empty = document.getElementById("empty-message");
    list.innerHTML = "";

    if (!titles.length) {
        empty.classList.remove("hidden");
        return;
    }
    empty.classList.add("hidden");

    titles.forEach(t => {
        const total = t.totalChapters || 0;
        const current = t.currentChapter || 0;
        const pct = total > 0 ? Math.min(100, Math.round((current / total) * 1000) / 10) : 0;

        const coverHtml = t.coverUrl
            ? `<img class="title-cover" src="${escapeHtml(t.coverUrl)}" alt="Обложка «${escapeHtml(t.name)}»" loading="lazy"
                   onerror="this.style.display='none'; this.nextElementSibling.style.display='flex';">`
            : "";
        const fallbackHtml = `<div class="cover-fallback" ${t.coverUrl ? 'style="display:none"' : ""}>${escapeHtml((t.name || "?").charAt(0).toUpperCase())}</div>`;

        const card = document.createElement("div");
        card.className = "title-card";
        card.innerHTML = `
            <div class="cover-wrap">
                ${coverHtml}
                ${fallbackHtml}
            </div>
            <div class="title-content">
                <div class="title-card-top">
                    <div>
                        <h3>${escapeHtml(t.name)}</h3>
                        <div class="title-meta">
                            ${escapeHtml(t.author || "Автор не указан")} · ${TYPE_LABELS[t.type] || t.type}
                            ${t.genre ? " · " + escapeHtml(t.genre) : ""}
                            ${t.rating ? " · ★ " + t.rating + "/10" : ""}
                        </div>
                    </div>
                    <span class="badge ${t.status}">${STATUS_LABELS[t.status] || t.status}</span>
                </div>
                <div>
                    <div class="progress-label">
                        <span>Глава ${current}${total > 0 ? " из " + total : ""}</span>
                        <span>${pct}%</span>
                    </div>
                    <div class="progress-wrap"><div class="progress-bar" style="width:${pct}%"></div></div>
                </div>
                <div class="card-actions">
                    <button class="btn primary small" data-action="plus" data-id="${t.id}">+1 глава</button>
                    <button class="btn small" data-action="edit" data-id="${t.id}">Изменить</button>
                    <button class="btn small" data-action="details" data-id="${t.id}">История и заметки</button>
                    <button class="btn danger small" data-action="delete" data-id="${t.id}">Удалить</button>
                </div>
            </div>
        `;
        list.appendChild(card);
    });
}

// Делегирование кликов по карточкам
document.getElementById("titles-list").addEventListener("click", async (e) => {
    const btn = e.target.closest("button[data-action]");
    if (!btn) return;
    const id = Number(btn.dataset.id);
    const action = btn.dataset.action;

    try {
        if (action === "plus") {
            await api(`/api/titles/${id}/progress/increment`, {
                method: "POST",
                body: JSON.stringify({ delta: 1 })
            });
            showToast("Прогресс обновлён: +1 глава");
            await loadTitles();
        } else if (action === "edit") {
            await openEditModal(id);
        } else if (action === "details") {
            await openDetailsModal(id);
        } else if (action === "delete") {
            if (!confirm("Удалить тайтл и всю его историю?")) return;
            await api(`/api/titles/${id}`, { method: "DELETE" });
            showToast("Тайтл удалён");
            await loadTitles();
        }
    } catch (err) {
        showToast("Ошибка: " + err.message);
    }
});

// ====== Модалка добавления / редактирования ======
const modalTitle = document.getElementById("modal-title");

function openAddModal() {
    document.getElementById("title-form").reset();
    document.getElementById("field-id").value = "";
    document.getElementById("modal-title-heading").textContent = "Новый тайтл";
    modalTitle.classList.remove("hidden");
}

async function openEditModal(id) {
    const t = await api(`/api/titles/${id}`);
    document.getElementById("field-id").value = t.id;
    document.getElementById("field-name").value = t.name || "";
    document.getElementById("field-author").value = t.author || "";
    document.getElementById("field-type").value = t.type || "MANGA";
    document.getElementById("field-genre").value = t.genre || "";
    document.getElementById("field-total").value = t.totalChapters || 0;
    document.getElementById("field-chapter").value = t.currentChapter || 0;
    document.getElementById("field-rating").value = t.rating || 0;
    document.getElementById("field-status").value = t.status || "READING";
    document.getElementById("field-url").value = t.sourceUrl || "";
    document.getElementById("field-cover").value = t.coverUrl || "";
    document.getElementById("modal-title-heading").textContent = "Редактировать тайтл";
    modalTitle.classList.remove("hidden");
}

document.getElementById("btn-open-add").addEventListener("click", openAddModal);
document.getElementById("btn-cancel-modal").addEventListener("click", () => modalTitle.classList.add("hidden"));
modalTitle.querySelector(".modal-backdrop").addEventListener("click", () => modalTitle.classList.add("hidden"));

document.getElementById("title-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = document.getElementById("field-id").value;
    const payload = {
        name: document.getElementById("field-name").value.trim(),
        author: document.getElementById("field-author").value.trim() || null,
        type: document.getElementById("field-type").value,
        genre: document.getElementById("field-genre").value.trim() || null,
        totalChapters: Number(document.getElementById("field-total").value) || 0,
        currentChapter: Number(document.getElementById("field-chapter").value) || 0,
        rating: Number(document.getElementById("field-rating").value) || 0,
        status: document.getElementById("field-status").value,
        sourceUrl: document.getElementById("field-url").value.trim() || null,
        coverUrl: document.getElementById("field-cover").value.trim() || null
    };

    try {
        if (id) {
            await api(`/api/titles/${id}`, { method: "PUT", body: JSON.stringify(payload) });
            // Обновим прогресс/историю отдельно, если глава изменилась
            await api(`/api/titles/${id}/progress`, {
                method: "PATCH",
                body: JSON.stringify({
                    chapter: payload.currentChapter,
                    status: payload.status
                })
            });
            showToast("Тайтл обновлён");
        } else {
            const created = await api("/api/titles", { method: "POST", body: JSON.stringify(payload) });
            if (payload.currentChapter > 0) {
                await api(`/api/titles/${created.id}/progress`, {
                    method: "PATCH",
                    body: JSON.stringify({ chapter: payload.currentChapter, status: payload.status })
                });
            }
            showToast("Тайтл добавлен");
        }
        modalTitle.classList.add("hidden");
        await loadTitles();
    } catch (err) {
        showToast("Ошибка: " + err.message);
    }
});

// ====== Модалка деталей (история + заметки) ======
const modalDetails = document.getElementById("modal-details");

async function openDetailsModal(id) {
    detailsTitleId = id;
    const t = await api(`/api/titles/${id}`);
    document.getElementById("details-title").textContent = t.name;
    document.getElementById("details-meta").textContent =
        `${TYPE_LABELS[t.type] || t.type} · ${t.author || "Автор не указан"} · Прогресс: глава ${t.currentChapter || 0} из ${t.totalChapters || "?"}`;
    const detailsCover = document.getElementById("details-cover");
    if (t.coverUrl) {
        detailsCover.src = t.coverUrl;
        detailsCover.classList.remove("hidden");
    } else {
        detailsCover.classList.add("hidden");
        detailsCover.removeAttribute("src");
    }
    await loadDetailsData();
    modalDetails.classList.remove("hidden");
}

async function loadDetailsData() {
    const [history, notes] = await Promise.all([
        api(`/api/titles/${detailsTitleId}/history`),
        api(`/api/titles/${detailsTitleId}/notes`)
    ]);

    const historyEl = document.getElementById("details-history");
    historyEl.innerHTML = history.length
        ? history.map(h => `
            <li>
                <span>Глава ${h.chapterNumber} <strong>(${h.chaptersReadDelta > 0 ? "+" : ""}${h.chaptersReadDelta})</strong></span>
                <span>${formatDate(h.recordedAt)}</span>
            </li>`).join("")
        : `<li><span>История пока пуста</span></li>`;

    const notesEl = document.getElementById("details-notes");
    notesEl.innerHTML = notes.length
        ? notes.map(n => `
            <li>
                <div>
                    ${escapeHtml(n.content)}
                    <span class="note-date">${formatDate(n.createdAt)}</span>
                </div>
                <button class="btn danger small" data-note-id="${n.id}">✕</button>
            </li>`).join("")
        : `<li><span>Заметок пока нет</span></li>`;
}

document.getElementById("btn-close-details").addEventListener("click", () => modalDetails.classList.add("hidden"));
modalDetails.querySelector(".modal-backdrop").addEventListener("click", () => modalDetails.classList.add("hidden"));

document.getElementById("note-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const input = document.getElementById("note-input");
    const content = input.value.trim();
    if (!content) return;
    try {
        await api(`/api/titles/${detailsTitleId}/notes`, {
            method: "POST",
            body: JSON.stringify({ content })
        });
        input.value = "";
        await loadDetailsData();
        showToast("Заметка добавлена");
    } catch (err) {
        showToast("Ошибка: " + err.message);
    }
});

document.getElementById("details-notes").addEventListener("click", async (e) => {
    const btn = e.target.closest("button[data-note-id]");
    if (!btn) return;
    try {
        await api(`/api/titles/notes/${btn.dataset.noteId}`, { method: "DELETE" });
        await loadDetailsData();
        showToast("Заметка удалена");
    } catch (err) {
        showToast("Ошибка: " + err.message);
    }
});

// ====== Аналитика ======
async function loadAnalytics() {
    try {
        const [summary, monthly, genres, speed] = await Promise.all([
            api("/api/analytics/summary"),
            api("/api/analytics/monthly"),
            api("/api/analytics/genres"),
            api("/api/analytics/speed")
        ]);
        renderSummary(summary);
        renderMonthly(monthly);
        renderGenres(genres);
        renderSpeed(speed);
    } catch (err) {
        showToast("Ошибка загрузки аналитики: " + err.message);
    }
}

function renderSummary(s) {
    const completed = (s.byStatus && s.byStatus.COMPLETED) || 0;
    const reading = (s.byStatus && s.byStatus.READING) || 0;
    const cards = [
        { value: s.totalTitles, label: "Всего тайтлов" },
        { value: s.totalChaptersRead, label: "Прочитано глав (по истории)" },
        { value: reading, label: "Читаю сейчас" },
        { value: completed, label: "Завершено" },
        { value: s.avgRating, label: "Средняя оценка" }
    ];
    document.getElementById("summary-cards").innerHTML = cards.map(c => `
        <div class="stat-card">
            <div class="stat-value">${c.value}</div>
            <div class="stat-label">${c.label}</div>
        </div>`).join("");
}

function renderMonthly(monthly) {
    const el = document.getElementById("monthly-chart");
    const max = Math.max(1, ...monthly.map(m => m.chapters));
    el.innerHTML = monthly.map(m => {
        const heightPct = Math.round((m.chapters / max) * 100);
        const [y, mo] = m.month.split("-");
        return `
            <div class="bar-col" title="${m.month}: ${m.chapters} глав">
                <div class="bar-value">${m.chapters || ""}</div>
                <div class="bar" style="height:${heightPct}%"></div>
                <div class="bar-label">${mo}.${y.slice(2)}</div>
            </div>`;
    }).join("");
}

function renderGenres(genres) {
    const el = document.getElementById("genre-chart");
    if (!genres.length) {
        el.innerHTML = `<p class="hint">Нет данных</p>`;
        return;
    }
    const max = Math.max(1, ...genres.map(g => g.chapters || g.titles || 0));
    el.innerHTML = genres.map(g => {
        const value = g.chapters || 0;
        const widthPct = Math.round((Math.max(value, g.titles) / max) * 100);
        return `
            <div class="genre-row">
                <div class="genre-row-head">
                    <span>${escapeHtml(g.genre)}</span>
                    <span>${g.chapters} глав · ${g.titles} тайтл(ов)</span>
                </div>
                <div class="genre-track"><div class="genre-fill" style="width:${widthPct}%"></div></div>
            </div>`;
    }).join("");
}

function renderSpeed(speed) {
    document.getElementById("speed-summary").textContent =
        `Средняя скорость чтения: ${speed.overallAvgChaptersPerDay} глав/день · всего прочитано: ${speed.totalChaptersRead} глав`;

    const body = document.getElementById("forecast-body");
    if (!speed.forecasts || !speed.forecasts.length) {
        body.innerHTML = `<tr><td colspan="5" class="hint">Нет активных тайтлов для прогноза</td></tr>`;
        return;
    }
    body.innerHTML = speed.forecasts.map(f => {
        let forecast = "Недостаточно данных";
        if (f.daysToFinish === 0) forecast = "Прочитано полностью";
        else if (f.daysToFinish !== null) {
            forecast = `${f.daysToFinish} дн. (до ${formatDate(f.estimatedFinishDate)})`;
        }
        return `
            <tr>
                <td>${escapeHtml(f.name)}</td>
                <td>${f.currentChapter} / ${f.totalChapters || "?"}</td>
                <td>${f.remainingChapters}</td>
                <td>${f.avgChaptersPerDay}</td>
                <td>${forecast}</td>
            </tr>`;
    }).join("");
}

// ====== Старт ======
document.addEventListener("DOMContentLoaded", async () => {
    await checkServerHealth();
    try {
        await loadTitles();
    } catch (err) {
        showToast("Не удалось загрузить библиотеку: " + err.message);
    }
});
