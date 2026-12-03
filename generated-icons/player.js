class Icons {
    static play = `<svg xmlns="http://www.w3.org/2000/svg" height="53px" viewBox="http://www.w3.org/2000/svg" width="53px" fill="#e3e3e3"><path d="m383-310 267-170-267-170v340Zm97 230q-82 0-155-31.5t-127.5-86Q143-252 111.5-325T80-480q0-83 31.5-156t86-127Q252-817 325-848.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 82-31.5 155T763-197.5q-54 54.5-127 86T480-80Zm0-60q142 0 241-99.5T820-480q0-142-99-241t-241-99q-141 0-240.5 99T140-480q0 141 99.5 240.5T480-140Zm0-340Z"/></svg>`;
    static pause = `<svg xmlns="http://www.w3.org/2000/svg" height="53px" viewBox="http://www.w3.org/2000/svg" width="53px" fill="#e3e3e3"><path d="M370-320h60v-320h-60v320Zm160 0h60v-320h-60v320ZM480-80q-82 0-155-31.5t-127.5-86Q143-252 111.5-325T80-480q0-83 31.5-156t86-127Q252-817 325-848.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 82-31.5 155T763-197.5q-54 54.5-127 86T480-80Zm0-60q142 0 241-99.5T820-480q0-142-99-241t-241-99q-141 0-240.5 99T140-480q0 141 99.5 240.5T480-140Zm0-340Z"/></svg>`;
    static remove = `<svg xmlns="http://www.w3.org/2000/svg" height="30px" viewBox="http://www.w3.org/2000/svg" width="30px" fill="#e3e3e3"><path d="M267.33-120q-27.5 0-47.08-19.58-19.58-19.59-19.58-47.09V-740H160v-66.67h192V-840h256v33.33h192V-740h-40.67v553.33q0 27-19.83 46.84Q719.67-120 692.67-120H267.33Zm425.34-620H267.33v553.33h425.34V-740Zm-328 469.33h66.66v-386h-66.66v386Zm164 0h66.66v-386h-66.66v386ZM267.33-740v553.33V-740Z"/></svg>`;
    static note = `<svg xmlns="http://www.w3.org/2000/svg" height="24px" viewBox="http://www.w3.org/2000/svg" width="24px" fill="currentColor"><path d="M287-167q-47-47-47-113t47-113q47-47 113-47 23 0 42.5 5.5T480-418v-422h240v160H560v400q0 66-47 113t-113 47q-66 0-113-47Z"/></svg>`;
    static artist = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="http://www.w3.org/2000/svg" fill="#e3e3e3"><path d="M748-560h132v60h-83v235q0 47-29 76t-76 29q-47 0-76-29t-29-76q0-47 29-76t76-29q17 0 31 4t25 12v-206ZM80-160v-94q0-32 17-61.5t51-44.5q75-33 133.5-46.5T400-420q47 0 90.5 7.5T581-388q-12 11-21 22.5T544-340q-32-10-68-15t-76-5q-58 0-109 11t-119 43q-16 8-24 22.5t-8 29.5v34h390q4 19 11.5 34t18.5 26H80Zm212-363q-42-42-42-108t42-108q42-42 108-42t108 42q42 42 42 108t-42 108q-42 42-108 42t-108-42Zm172.5-43.5Q490-592 490-631t-25.5-64.5Q439-721 400-721t-64.5 25.5Q310-670 310-631t25.5 64.5Q361-541 400-541t64.5-25.5ZM400-631Zm0 411Z"/></svg>`;
}

/* ---------- Helpers ------------------------------------------------------ */

class Utils {
    static formatTime(seconds) {
        if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
        seconds = Math.floor(seconds);
        const h = Math.floor(seconds / 3600);
        const m = Math.floor((seconds % 3600) / 60);
        const s = seconds % 60;
        const pad = n => String(n).padStart(2, "0");
        return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${m}:${pad(s)}`;
    }

    /** Smoothly scroll `container` so `element` is vertically centred. */
    static scrollToElement(container, element, duration = 1000) {
        const start = container.scrollTop;
        const target =
            element.getBoundingClientRect().top -
            container.getBoundingClientRect().top +
            container.scrollTop -
            (container.clientHeight - element.offsetHeight) / 2;
        const distance = target - start;
        let startTime = null;

        const animate = time => {
            if (startTime === null) startTime = time;
            const p = Math.min((time - startTime) / duration, 1);
            const eased = p < 0.5 ? 2 * p * p : 1 - Math.pow(-2 * p + 2, 2) / 2;
            container.scrollTop = start + distance * eased;
            if (p < 1) requestAnimationFrame(animate);
        };
        requestAnimationFrame(animate);
    }
}

/* ---------- Backend access ---------------------------------------------- */

class Api {
    static async metadata(id) {
        const res = await fetch("/api/metadata/" + id);
        return res.json();
    }

    static async queueTracks(params) {
        let url = "/api/random/tracks";
        if (params.get("playlist_url")) {
            url = params.get("playlist_url");
        } else if (params.get("artist")) {
            url = `/api/artist?artist_name=${params.get("artist")}`;
        }
        const res = await fetch(url);
        if (!res.ok) throw new Error(`Failed to load queue: ${res.status}`);
        return res.json();
    }

    static post(url, body) {
        return fetch(url, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
        });
    }

    static registerView(audioId, time) {
        return Api.post("/api/updatesongviews", {
            audio_id: audioId,
            endpoint: Math.floor(time),
        }).then(r => r.json());
    }

    static updateSongTime(audioId, time) {
        return Api.post("/api/updatesongviews", {
            audio_id: audioId,
            endpoint: Math.floor(time),
            update_only: true,
        });
    }
}

/* ---------- Theme / colours --------------------------------------------- */

class ThemeManager {
    constructor({ player, progress, background, overlay }) {
        this.player = player;
        this.progress = progress;
        this.background = background;
        this.overlay = overlay;
    }

    setPWAColor(color) {
        document.querySelector('meta[name="theme-color"]')?.setAttribute("content", color);
    }

    /** Average colour of everything outside the centred square of the image. */
    averageSideColor(img, ctx) {
        const w = img.naturalWidth;
        const h = img.naturalHeight;
        const size = Math.min(w, h);
        const left = Math.floor((w - size) / 2);
        const top = Math.floor((h - size) / 2);
        const data = ctx.getImageData(0, 0, w, h).data;
        const step = Math.max(1, Math.floor(Math.sqrt((w * h) / 10000)));

        let r = 0, g = 0, b = 0, count = 0;
        for (let y = 0; y < h; y += step) {
            for (let x = 0; x < w; x += step) {
                if (x >= left && x < left + size && y >= top && y < top + size) continue;
                const i = (y * w + x) * 4;
                r += data[i];
                g += data[i + 1];
                b += data[i + 2];
                count++;
            }
        }
        if (!count) return "#000";
        return `rgb(${Math.round(r / count)}, ${Math.round(g / count)}, ${Math.round(b / count)})`;
    }

    /** Resolves once the image is loaded, then applies the colours. */
    apply(img) {
        if (!img.complete || !img.naturalWidth) {
            return new Promise((resolve, reject) => {
                img.addEventListener("load", () => resolve(this.apply(img)), { once: true });
                img.addEventListener("error", () => reject(new Error("Image failed to load")), { once: true });
            });
        }

        const url = img.currentSrc || img.src;
        const box = this.player.getBoundingClientRect();
        const hasSideBars = img.naturalWidth / img.naturalHeight < box.width / box.height;

        let color = "#000";
        try {
            const canvas = document.createElement("canvas");
            canvas.width = img.naturalWidth;
            canvas.height = img.naturalHeight;
            const ctx = canvas.getContext("2d", { willReadFrequently: true });
            ctx.drawImage(img, 0, 0);
            color = this.averageSideColor(img, ctx);
        } catch (err) {
            console.warn("Cannot sample image pixels; image may be cross-origin.", err);
        }

        this.player.style.background = `linear-gradient(
            to top,
            color-mix(in srgb, ${color} 20%, black) 6%,
            ${color} 100%
        )`;

        this.progress.style.accentColor = color;
        this.progress.style.setProperty("--played-color", color);

        document.body.style.minHeight = "100vh";
        document.body.style.margin = "0";
        document.body.style.background = `linear-gradient(
            to top left,
            color-mix(in srgb, ${color} 6%, rgb(20, 19, 19)),
            color-mix(in srgb, ${color} 30%, rgb(17, 16, 16))
        )`;

        this.setPWAColor(color);

        this.background.style.backgroundColor = color;
        this.background.style.backgroundImage = `url("${url}")`;

        this.overlay.style.background = `linear-gradient(
            to top,
            color-mix(in srgb, ${color} 15%, black) 10%,
            ${color} 100%
        )`;
        this.overlay.style.opacity = "0.95";

        window.bg_img = url;
        for (const page of ["home_page", "track_page", "you_page", "artist_page"]) {
            window[page]?.body.style.setProperty("--bg-url", `url('${url}')`);
        }

        return { url, img, element: this.player, leftColor: color, rightColor: color, hasSideBars };
    }
}

/* ---------- Generic slide-in panel -------------------------------------- */

class SlidePanel {
    constructor(panel, toggleButton, openClass) {
        this.panel = panel;
        this.openClass = openClass;

        toggleButton.addEventListener("click", e => {
            e.stopPropagation();
            this.open();
        });
        panel.addEventListener("click", e => e.stopPropagation());
        document.addEventListener("click", () => this.close());
    }

    get isOpen() {
        return this.panel.classList.contains(this.openClass);
    }
    open() {
        this.panel.classList.add(this.openClass);
    }
    close() {
        this.panel.classList.remove(this.openClass);
    }
}

/* ---------- Queue -------------------------------------------------------- */

class Queue extends SlidePanel {
    constructor(panel, toggleButton, urlParams, onSelect) {
        super(panel, toggleButton, "queuetranslate");
        this.params = urlParams;
        this.onSelect = onSelect; // (id) => void
        this.initialised = false;
        this.dragged = null;

        // first child acts as a close handle
        panel.firstElementChild?.addEventListener("click", () => this.close());
        this.bindDragAndDrop();
    }

    get playing() {
        return this.panel.querySelector(".playing");
    }

    has(id) {
        return !!document.getElementById(id);
    }

    createCard(info) {
        const card = document.createElement("div");
        card.className = "track";
        card.draggable = true;
        card.id = info.id;
        card.info = info;
        card.delete = () => card.remove();

        const img = document.createElement("img");
        img.src = info.thumbnail + "?maxres=0";

        const text = document.createElement("div");
        const title = document.createElement("div");
        const artists = document.createElement("div");
        title.innerText = info.title;
        artists.innerText = info.artists;
        text.append(title, artists);

        const del = document.createElement("button");
        del.className = "delete-queue";
        del.innerHTML = Icons.remove;
        del.addEventListener("click", e => {
            e.stopPropagation();
            card.delete();
        });

        card.addEventListener("click", () => this.onSelect(info.id));
        card.append(img, text, del);
        return card;
    }

    /** Append to the end of the queue. */
    add(info) {
        if (this.has(info.id)) return;
        this.panel.appendChild(this.createCard(info));
    }

    /** Put the track right after the one that is playing. */
    addNext(info) {
        const existing = document.getElementById(info.id);
        const card = existing || this.createCard(info);
        this.moveAfterPlaying(card);
    }

    moveAfterPlaying(card) {
        const playing = this.playing;
        if (playing && playing !== card) {
            playing.after(card);
        } else if (!playing) {
            this.panel.insertBefore(card, this.panel.querySelector(".track"));
        }
    }

    /** Make sure the current track is in the queue and mark it as playing. */
    setPlaying(info) {
        const card = document.getElementById(info.id) || this.createCard(info);
        this.moveAfterPlaying(card);
        this.panel.querySelectorAll(".track").forEach(t => t.classList.remove("playing"));
        card.classList.add("playing");
    }

    async init() {
        if (this.initialised) return;
        const data = await Api.queueTracks(this.params);
        for (const info of data.slice(0, 40)) this.add(info);
        this.initialised = true;
    }

    neighbourId(direction) {
        const current = this.playing;
        const sibling = current && current[direction];
        return sibling?.info?.id ?? null;
    }

    bindDragAndDrop() {
        const container = this.panel;
        let holdTimer = null;
        let pointerId = null;
        let pointerStart = null;

        const finish = () => {
            clearTimeout(holdTimer);
            holdTimer = null;
            pointerId = null;
            pointerStart = null;
            this.dragged?.classList.remove("dragging");
            this.dragged = null;
        };

        const moveBefore = (dragged, target, clientX, clientY) => {
            if (!dragged || !target || target === dragged) return;

            const items = [...container.querySelectorAll(".track")];
            const first = new Map(items.map(item => [item, item.getBoundingClientRect()]));
            const rect = target.getBoundingClientRect();
            const isColumn = getComputedStyle(container).flexDirection.startsWith("column");
            const after = isColumn
                ? clientY > rect.top + rect.height / 2
                : clientX > rect.left + rect.width / 2;
            const reference = after ? target.nextElementSibling : target;
            if (reference === dragged) return;

            container.insertBefore(dragged, reference);

            items.forEach(item => {
                const from = first.get(item);
                const to = item.getBoundingClientRect();
                const dx = from.left - to.left;
                const dy = from.top - to.top;
                if (!dx && !dy) return;
                item.animate(
                    [{ transform: `translate(${dx}px, ${dy}px)` }, { transform: "translate(0, 0)" }],
                    { duration: 220, easing: "cubic-bezier(0.22, 1, 0.36, 1)" }
                );
            });
        };

        container.addEventListener("dragstart", e => {
            const track = e.target.closest(".track");
            if (!track) return;
            this.dragged = track;
            track.classList.add("dragging");
            if (e.dataTransfer) {
                e.dataTransfer.effectAllowed = "move";
                e.dataTransfer.setData("text/plain", track.id);
                const blank = new Image();
                blank.src = "data:image/gif;base64,R0lGODlhAQABAAD/ACwAAAAAAQABAAACADs=";
                e.dataTransfer.setDragImage(blank, 0, 0);
            }
        });

        container.addEventListener("dragover", e => {
            e.preventDefault();
            if (e.dataTransfer) e.dataTransfer.dropEffect = "move";
            moveBefore(this.dragged, e.target.closest(".track"), e.clientX, e.clientY);
        });

        container.addEventListener("drop", e => e.preventDefault());
        container.addEventListener("dragend", finish);

        container.addEventListener("pointerdown", e => {
            if (e.pointerType === "mouse" || e.target.closest("button")) return;

            const track = e.target.closest(".track");
            if (!track) return;

            pointerId = e.pointerId;
            pointerStart = { x: e.clientX, y: e.clientY };
            holdTimer = setTimeout(() => {
                if (pointerId !== e.pointerId) return;
                this.dragged = track;
                track.classList.add("dragging");
                track.setPointerCapture?.(e.pointerId);
                if (navigator.vibrate) navigator.vibrate(20);
            }, 220);
        });

        container.addEventListener("pointermove", e => {
            if (e.pointerId !== pointerId) return;

            if (!this.dragged) {
                const dx = Math.abs(e.clientX - pointerStart.x);
                const dy = Math.abs(e.clientY - pointerStart.y);
                if (dx > 10 || dy > 10) finish();
                return;
            }

            if (e.cancelable) e.preventDefault();
            const hit = document.elementFromPoint(e.clientX, e.clientY);
            moveBefore(this.dragged, hit?.closest(".track"), e.clientX, e.clientY);
        }, { passive: false });

        container.addEventListener("pointerup", finish);
        container.addEventListener("pointercancel", finish);
    }
}

/* ---------- Artists panel ------------------------------------------------ */

class ArtistsPanel {
    constructor(panel, onSelect) {
        this.panel=panel;
        this.onSelect = onSelect; // (url) => void
    }

    render(artist_object) {
        
        this.panel.innerHTML = "";
        let n=0;
        for (const raw of artist_object) {
            const name = raw.name.trim();
            const btn = document.createElement("button");
            btn.className = "artist_";
            const label = document.createElement("div");
            label.innerText = name;

            btn.append(label);
            btn.addEventListener("click", () =>
                this.onSelect(`/artist?artist_id=${raw.id}`)
            );
            this.panel.appendChild(btn);
            n++;
        }
    }
}

/* ---------- Lyrics ------------------------------------------------------- */

class LyricsView {
    constructor(container, audio) {
        this.container = container;
        this.audio = audio;
        this.lines = {};
        this.times = [];
        this.currentIndex = -1;
    }

    get visible() {
        return this.container.style.display !== "none";
    }

    clear() {
        this.container.innerHTML = "";
        this.currentIndex = -1;
    }

    /** `lrc` maps "seconds" -> text; blank text becomes a music-note icon. */
    render(lrc) {
        this.clear();
        this.lines = lrc;
        this.times = Object.keys(lrc).map(parseFloat);

        Object.keys(lrc).forEach((key, i) => {
            const btn = document.createElement("button");
            btn.classList.add("lyric");
            btn.id = i;
            if (lrc[key].trim() !== "") btn.textContent = lrc[key];
            else btn.innerHTML = Icons.note;
            btn.addEventListener("click", () => (this.audio.currentTime = parseFloat(key)));
            this.container.appendChild(btn);
        });
    }

    /** Highlight the line for `time`; returns true when the line changed. */
    update(time) {
        for (let i = 0; i < this.times.length; i++) {
            const next = i + 1 < this.times.length ? this.times[i + 1] : Infinity;
            if (time >= this.times[i] && time < next) {
                if (this.currentIndex === i) return false;
                this.currentIndex = i;
                this.container.querySelectorAll(".lyric").forEach(l => l.classList.remove("highlight"));
                const el = document.getElementById(i);
                Utils.scrollToElement(this.container, el, 500);
                el.classList.add("highlight");
                return true;
            }
        }
        return false;
    }
}

/* ---------- Video -------------------------------------------------------- */

class VideoController {
    constructor(video, toggle, { interval = 10000, margin = 15 } = {}) {
        this.video = video;
        this.toggle = toggle;
        this.interval = interval;
        this.margin = margin;
        this.timer = null;

        video.currentTime = 10;
        toggle.style.display = "none";

        video.addEventListener("play", () => this.startRandomSeek());
        video.addEventListener("pause", () => this.stopRandomSeek());
        if (!video.paused) this.startRandomSeek();

        toggle.addEventListener("click", () => (this.isHidden ? this.show() : this.hide()));
    }

    get isHidden() {
        return this.video.classList.contains("hidden");
    }

    show() {
        this.video.classList.remove("hidden");
        this.toggle.classList.add("enabled");
    }
    hide() {
        this.video.classList.add("hidden");
        this.toggle.classList.remove("enabled");
    }

    setSource(url) {
        if (url && url !== "na") {
            this.toggle.classList.remove("unavailable");
            this.video.src = url;
        } else {
            this.toggle.classList.add("unavailable");
        }
    }
    reset() {
        this.video.src = "";
    }

    play() {
        this.video.play();
    }
    pause() {
        this.video.pause();
    }

    startRandomSeek() {
        if (this.timer) return;
        this.timer = setInterval(() => {
            const min = this.margin;
            const max = this.video.duration - this.margin;
            if (!Number.isFinite(max) || max <= min) return;
            this.video.currentTime = min + Math.random() * (max - min);
        }, this.interval);
    }
    stopRandomSeek() {
        clearInterval(this.timer);
        this.timer = null;
    }
}

/* ---------- Layout: mini / full player, lyrics vs artwork ---------------- */

class LayoutController {
    constructor({ player, artwork, lyrics, lyricsToggle, background, overlay, videoToggle, video, iframe }) {
        this.player = player;
        this.artwork = artwork;
        this.lyrics = lyrics; // LyricsView
        this.lyricsToggle = lyricsToggle;
        this.background = background;
        this.overlay = overlay;
        this.videoToggle = videoToggle;
        this.video = video; // VideoController
        this.iframe = iframe;

        this.lyrics.container.style.display = "none";
        this.background.style.display = "none";

        const toggle = () => {
            if (this.isMini) this.maximize();
            else this.lyrics.visible ? this.hideLyrics() : this.showLyrics();
        };
        artwork.addEventListener("click", toggle);
        lyricsToggle.addEventListener("click", toggle);

        document.getElementById("close").addEventListener("click", () => {
            if (!this.isMini) this.minimize();
        });

        // start mini in landscape, full in portrait
        const { clientHeight: h, clientWidth: w } = document.documentElement;
        h < w ? this.minimize() : this.maximize();
    }

    get isMini() {
        return this.player.classList.contains("miniplayer");
    }

    minimize() {
        this.video.hide();
        this.hideLyrics();
        this.player.classList.replace("player", "miniplayer");
        if (!this.iframe.src) this.iframe.setAttribute("src", "/");
    }

    maximize() {
        this.player.classList.replace("miniplayer", "player");
    }

    hideLyrics() {
        const art = this.artwork;
        this.lyrics.container.style.display = "none";
        this.lyricsToggle.classList.remove("enabled");
        art.style.display = "flex";
        this.background.style.display = "none";
        this.overlay.style.display = "none";
        art.style.transform = "scale(0)";

        requestAnimationFrame(() =>
            requestAnimationFrame(() => {
                art.style.transform = "scale(1)";
                this.videoToggle.style.display = "none";
            })
        );
    }

    showLyrics() {
        const art = this.artwork;
        art.style.transform = "scale(0)";
        this.lyricsToggle.classList.add("enabled");
        const onEnd = e => {
            if (e.propertyName !== "transform") return;
            art.style.display = "none";
            this.lyrics.container.style.display = "flex";
            this.overlay.style.display = "block";
            this.background.style.display = "block";
            this.videoToggle.style.display = "flex";
            art.removeEventListener("transitionend", onEnd);
        };
        art.addEventListener("transitionend", onEnd);
    }
}

/* ---------- Like button -------------------------------------------------- */

class LikeButton {
    constructor(button) {
        this.button = button;
        this.icon = button.firstElementChild;
        this.label = button.lastElementChild;
        this.targetUrl = null;
        button.addEventListener("click", () => this.toggle());
    }

    set({ url, liked, likes }) {
        this.targetUrl = url;
        this.icon.classList.toggle("active", !!liked);
        this.label.innerText = "likes | " + likes;
    }

    async toggle() {
        this.icon.classList.toggle("active");
        try {
            const res = await Api.post(this.targetUrl, { is_liked: this.icon.classList.contains("active") });
            const data = await res.json();

            if (res.status === 401) {
                alert("Please login to like this song.");
                this.icon.classList.toggle("active");
                return;
            }
            if (!res.ok) throw new Error(data.error || "Something went wrong");
            this.label.innerText = "likes | " + (data.likes || 0);
        } catch (err) {
            alert(err.message);
            this.icon.classList.toggle("active");
        }
    }
}

/* ---------- Audio transport (progress bar, buttons, media session) ------- */

class AudioController {
    constructor({ audio, progress, playButton, loopButton, currentTimeEl, durationEl, prev, next }) {
        this.audio = audio;
        this.progress = progress;
        this.playButton = playButton;
        this.loopButton = loopButton;
        this.currentTimeEl = currentTimeEl;
        this.durationEl = durationEl;
        this.prev = prev;
        this.next = next;

        this.onTimeUpdate = () => {}; // set by MusicPlayer
        this.onPlayToggle = null;     // set by MusicPlayer
        this.lastNativePositionUpdate = 0;

        this.bind();
    }

    bind() {
        const a = this.audio;

        this.progress.addEventListener("input", () => {
            a.currentTime = (this.progress.value / 100) * a.duration;
            this.progress.style.setProperty("--played-progress", `${this.progress.value}%`);
        });

        a.addEventListener("timeupdate", () => {
            this.updateProgress();
            this.onTimeUpdate(a.currentTime);
        });
        ["progress", "durationchange", "loadedmetadata"].forEach(ev =>
            a.addEventListener(ev, () => this.updateBuffer())
        );

        a.addEventListener("play", () => {
            this.playButton.innerHTML = Icons.pause;
            document.querySelector(".playing")?.classList.remove("paused");
            this.updateMediaSessionState();
        });
        a.addEventListener("pause", () => {
            this.playButton.innerHTML = Icons.play;
            document.querySelector(".playing")?.classList.add("paused");
            this.updateMediaSessionState();
        });

        this.playButton.addEventListener("click", () => this.toggle());

        document.addEventListener("keydown", e => {
            if (e.code === "Space") {
                e.preventDefault();
                a.paused ? a.play() : a.pause();
            }
        });

        this.loopButton.addEventListener("click", () => {
            a.loop = !a.loop;
            this.loopButton.classList.toggle("enabled", a.loop);
        });
    }

    toggle() {
        if (this.audio.paused) {
            this.audio.play();
            this.onPlayToggle?.(true);
        } else {
            this.audio.pause();
            this.onPlayToggle?.(false);
        }
    }
    jump_to(time){
        this.audio.currentTime=time;
    }
    updateProgress() {
        const pct = (this.audio.currentTime / this.audio.duration) * 100 || 0;
        this.progress.value = pct;
        this.progress.style.setProperty("--played-progress", `${pct}%`);
        this.currentTimeEl.textContent = Utils.formatTime(this.audio.currentTime);
        this.updateMediaSessionState();
    }

    updateBuffer() {
        const a = this.audio;
        if (!this.progress || !a.duration) return;
        let end = 0;
        for (let i = 0; i < a.buffered.length; i++) end = Math.max(end, a.buffered.end(i));
        this.progress.style.setProperty("--buffer-progress", `${(end / a.duration) * 100}%`);
    }

    load({ id, url, duration, startPoint = 0 }) {
        const a = this.audio;
        a.audio_id = id;
        a.start_point = startPoint;
        a.addEventListener("canplay", () => (a.currentTime = a.start_point ?? 0), { once: true });
        a.src = url;
        this.durationEl.textContent = Utils.formatTime(duration);
    }

    setMediaSession({ title, artist, album, artworkUrl }, { onNext, onPrev }) {
        const a = this.audio;
        const artistName = Array.isArray(artist) ? artist.join(", ") : (artist || "Artist Name");
        const artwork = artworkUrl
            ? [{ src: artworkUrl, sizes: "720x720", type: "image/webp" }]
            : [];
        const ms = navigator.mediaSession || null;
        const native = window.Capacitor?.Plugins?.MediaSession || null;

        if (ms) {
            ms.metadata = new MediaMetadata({
                title,
                artist: artistName,
                album: album || "My Music",
                artwork,
            });
        }

        const nativeMetadata = native?.setMetadata
            ? native.setMetadata({ title, artist: artistName, album: album || "My Music", artwork })
            : null;
        nativeMetadata?.catch?.(err => console.warn("Native media metadata unavailable:", err));

        const seek = (details, fallback) => {
            if (Number.isFinite(details?.seekTime)) {
                a.currentTime = Math.min(a.duration || Infinity, Math.max(0, details.seekTime));
            } else {
                fallback();
            }
        };

        const handlers = {
            play: () => a.paused ? a.play() : undefined,
            pause: () => a.paused ? undefined : a.pause(),
            seekbackward: details => seek(details, () => {
                a.currentTime = Math.max(0, a.currentTime - 10);
            }),
            seekforward: details => seek(details, () => {
                a.currentTime = Math.min(a.duration || Infinity, a.currentTime + 10);
            }),
            seekto: details => seek(details, () => undefined),
            previoustrack: onPrev,
            nexttrack: onNext,
            stop: () => {
                a.pause();
                a.currentTime = 0;
            },
        };

        for (const [action, handler] of Object.entries(handlers)) {
            try {
                ms?.setActionHandler(action, handler);
            } catch (err) {
                console.warn(`Media action unavailable: ${action}`, err);
            }

            native?.setActionHandler?.({ action }, details => handler(details || {}))
                ?.catch?.(err => console.warn(`Native media action unavailable: ${action}`, err));
        }

        this.updateMediaSessionState(true);
    }

    updateMediaSessionState(force = false) {
        const a = this.audio;
        const now = Date.now();
        if (!force && now - this.lastNativePositionUpdate < 1000) return;
        this.lastNativePositionUpdate = now;

        const playbackState = a.paused ? "paused" : "playing";
        if (navigator.mediaSession) navigator.mediaSession.playbackState = playbackState;

        const native = window.Capacitor?.Plugins?.MediaSession;
        if (native) {
            native.setPlaybackState?.({ playbackState })
                ?.catch?.(err => console.warn("Native playback state unavailable:", err));

            const duration = Number.isFinite(a.duration) ? a.duration : 0;
            native.setPositionState?.({
                duration,
                playbackRate: a.playbackRate || 1,
                position: Math.min(a.currentTime || 0, duration || (a.currentTime || 0)),
            })?.catch?.(err => console.warn("Native playback position unavailable:", err));
        }
    }
}

/* ---------- Orchestrator ------------------------------------------------- */

class MusicPlayer {
    constructor() {
        const $ = id => document.getElementById(id);

        this.urlParams = new URLSearchParams(window.location.search);
        this.songId = this.urlParams.get("song");
        this.viewTimer = null;

        this.el = {
            player: $("player"),
            audio: $("audio"),
            iframe: $("emm"),
            title: $("song-title"),
            album: $("album"),
            artworkImg: $("artwork-img"),
            views: $("views"),
            loading: document.querySelector(".loading"),
        };
        

        this.theme = new ThemeManager({
            player: this.el.player,
            progress: $("progress"),
            background: $("bg-image"),
            overlay: $("overlay"),
        });

        this.audioCtl = new AudioController({
            audio: this.el.audio,
            progress: $("progress"),
            playButton: $("play"),
            loopButton: $("loop-btn"),
            currentTimeEl: $("current-time"),
            durationEl: $("duration"),
            prev: $("prev"),
            next: $("next"),
        });

        this.lyrics = new LyricsView($("lyrics-container"), this.el.audio);
        this.video = new VideoController($("video"), $("video-toggle"));
        this.like = new LikeButton($("like"));

        this.queue = new Queue(
            document.querySelector(".queue"),
            $("toggle-queue"),
            this.urlParams,
            id => this.select(id)
        );

        this.artists = new ArtistsPanel(
            document.querySelector(".artists_"),
            url => {
                this.el.iframe.setAttribute("src", url);
                this.layout.minimize();
            }
        );

        this.layout = new LayoutController({
            player: this.el.player,
            artwork: $("artwork"),
            lyrics: this.lyrics,
            lyricsToggle: $("lyrics-toggle"),
            background: $("bg-image"),
            overlay: $("overlay"),
            videoToggle: $("video-toggle"),
            video: this.video,
            iframe: this.el.iframe,
        });

        this.bindEvents();
        this.exposeGlobals();
    }

    /* ----- wiring ----- */

    bindEvents() {
        // Next / previous / auto-advance (bound once, resolved dynamically)
        document.getElementById("next").addEventListener("click", () => this.playNext());
        document.getElementById("prev").addEventListener("click", () => this.playPrev());
        this.el.audio.addEventListener("ended", () => this.playNext());

        this.audioCtl.onTimeUpdate = t => {
            if (this.lyrics.update(t)) {
                const audio = this.el.audio;
                const t2 = t > audio.duration * 0.9 ? 0 : t;
                Api.updateSongTime(audio.audio_id, t2);
            }
        };
        this.audioCtl.onPlayToggle = playing => (playing ? this.video.play() : this.video.pause());

        // reload when coming back via history
        window.addEventListener("pageshow", e => {
            const navType = performance.getEntriesByType("navigation")[0]?.type;
            if (e.persisted || navType === "back_forward") window.location.reload();
        });

        document.body.addEventListener("contextmenu", e => e.preventDefault());

        this.waitForAllMedia(this.el.player).then(() => this.el.iframe.setAttribute("src", "/"));
    }

    /** Hooks that other pages / scripts rely on. */
    exposeGlobals() {
        window.add_queue = info => this.queue.add(info);
        window.add_next = info => this.queue.addNext(info);
        window.fetch_metadata = id => this.loadTrack(id);
        window.route_parent = id => this.setUrlSong(id);
        window.play_next_song = () => this.playNext();
        window.play_prev_song = () => this.playPrev();
    }

    /* ----- navigation ----- */

    setUrlSong(id) {
        const url = new URL(window.location.href);
        url.searchParams.set("song", id);
        history.replaceState({}, "", url);
    }

    select(id) {
        this.setUrlSong(id);
        this.loadTrack(id);
    }

    playNext() {
        const id = this.queue.neighbourId("nextElementSibling");
        if (id) this.select(id);
    }

    playPrev() {
        const id = this.queue.neighbourId("previousElementSibling");
        if (id) this.select(id);
    }

    /* ----- track loading ----- */

    async loadTrack(id) {
        this.video.reset();
        const data = await Api.metadata(id);

        // lyrics must start at 0.00
        let lrc = data.lyrics;
        if (parseFloat(Object.keys(lrc)[0]) !== 0) lrc = { "0.00": " ", ...lrc };
        const title = decodeURIComponent(data.title);
        const artistNames = data.artists.split(",");
        const artistIds=data.artist_ids.split(",");
        const thumb = data.thumbnail;
        const album_id=data.album_id;
        const endpoint=data.endpoint;
        const artists_object = data.artists_object || [];
        this.artists.render(artists_object);
        this.like.set({ url: "api/metadata/" + id, liked: data.is_liked, likes: data.likes });
        this.el.views.lastElementChild.innerText = "views | " + (data.views || 0);
        this.album_id=album_id;
        this.video.setSource(data.video);
        this.audioCtl.endpoint=endpoint;
        this.audioCtl.load({ id: data.id, url: data.audio, duration: data.duration ,startPoint:this.audioCtl.endpoint});

        clearTimeout(this.viewTimer);

        this.el.title.textContent = title;
        this.el.album.textContent = data.album;
        this.el.album.redirect=`/album-page/${this.album_id}`;
        this.el.album.onclick=()=>{
            this.layout.minimize();
            this.layout.iframe.src=this.el.album.redirect;
        }
        this.el.artworkImg.src = thumb + "?maxres=1";
        this.theme.apply(this.el.artworkImg);

        await this.showTrack(lrc, data.id, data);

        this.audioCtl.setMediaSession(
            { title, artist: artistNames, album: data.album, artworkUrl: thumb },
            { onNext: () => this.playNext(), onPrev: () => this.playPrev() }
        );

        this.el.loading.style.display = "none";
    }

    async showTrack(lrc, id, info) {
        // count a view if the track is still playing after 2s
        this.viewTimer = setTimeout(() => {
            Api.registerView(id, this.el.audio.currentTime).then(console.log).catch(console.error);
        }, 6000);

        this.queue.setPlaying(info);
        this.lyrics.render(lrc);
        await this.queue.init();
    }

    /* ----- misc ----- */

    async waitForAllMedia(container) {
        const media = [...container.querySelectorAll("img, audio, video")];
        await Promise.all(
            media.map(
                el =>
                    new Promise(resolve => {
                        const isImg = el.tagName === "IMG";
                        const ready = isImg ? el.complete : el.readyState >= 3;
                        if (ready) return resolve();
                        el.addEventListener(isImg ? "load" : "canplay", resolve, { once: true });
                        el.addEventListener("error", resolve, { once: true });
                    })
            )
        );
    }

    start() {
        this.loadTrack(this.songId);
    }
}
/* ---------- Boot --------------------------------------------------------- */
const musicPlayer = new MusicPlayer();
window.musicPlayer = musicPlayer;
musicPlayer.start();